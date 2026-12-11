package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.generator;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.client.machine.HoverBoxOverlay;
import net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.Scene;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.power.PowerTestInit;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Generator hover state, load and fuel countdown.
 *
 * <p>{@code f111_p05_burning}: the hover box says "Burning", "Load: 180 / 200 FE/t", and "Fuel:
 * 1:20". {@code f111_p05_idle}: the other Basic Generator says "Idle" with empty fuel. {@code
 * f111_p05_overload}: the first generator says "Overload" in the fault colour and shows demand
 * above supply and the paused fuel time.
 */
public final class GeneratorHoverClientGameTest implements FabricClientGameTest {
    static final String FUEL_END = "synced_fuel_end_game_time";
    static final String FUEL_HELD = "synced_fuel_ticks_left";
    private static final String BURNING = "synced_burning";
    private static final String DEMAND = "synced_load_demand";
    private static final String SUPPLY = "synced_load_supply";
    private static final BlockPos GENERATOR = Fixture.MASTER;
    private static final BlockPos IDLE = GENERATOR.west(2);
    private static final BlockPos LOAD = GENERATOR.east();
    private static final int DEMAND_FE_PER_TICK = 180;
    private static final int SUPPLY_FE_PER_TICK = 200;
    private static final int OVERLOAD_FE_PER_TICK = 210;
    private static final int COAL_BURN_TICKS = 1_600;
    private static final int PREVIEW_BURN_TICKS = 100;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        require(
                NublarConfig.basicOutputFePerTick() == SUPPLY_FE_PER_TICK
                        && NublarConfig.overloadTrips(),
                "The specified hover examples require default generator output and trips");
        try (var world = Fixture.createWorld(context)) {
            Scene scene = new Scene(context, world);
            scene.place(GENERATOR, BlockInit.BASIC_GENERATOR.get());
            scene.place(IDLE, BlockInit.BASIC_GENERATOR.get());
            scene.place(LOAD, PowerTestInit.CONSUMER.get());
            scene.aim(IDLE);
            captureIdle(scene);
            captureBurning(scene);
            captureOverload(scene);
        }
    }

    private static void captureIdle(Scene scene) {
        scene.world
                .getServer()
                .runOnServer(server ->
                        require(
                                !generator(server.overworld(), IDLE).hasFuel(),
                                "The idle generator has fuel"));
        scene.context.waitFor(client -> hudText(client).contains("Idle"));
        scene.context.runOnClient(client -> {
            CompoundTag sync = syncTag(client, IDLE);
            require(
                    !sync.getBooleanOr(BURNING, true)
                            && !sync.getBooleanOr("tripped", true)
                            && sync.getIntOr(DEMAND, -1) == 0
                            && sync.getIntOr(SUPPLY, -1) == 0
                            && sync.getLongOr(FUEL_END, -1) == 0
                            && sync.getLongOr(FUEL_HELD, -1) == 0,
                    "Idle sync must show no load, burn, fault or fuel");
            requireHover(client, IDLE, "Idle", "Load: 0 / 0 FE/t", "Fuel: 0:00");
        });
        scene.capture("f111_p05_idle");
    }

    private static void captureBurning(Scene scene) {
        setDraw(scene, DEMAND_FE_PER_TICK);
        scene.aim(GENERATOR);
        // Start near the end of a lit coal with one more in the slot. This gives the load
        // packet and hover delay time to settle before the display reaches exactly 1:20.
        scene.command(
                "data merge block "
                        + GENERATOR.getX()
                        + " "
                        + GENERATOR.getY()
                        + " "
                        + GENERATOR.getZ()
                        + " {burn_ticks_left:"
                        + PREVIEW_BURN_TICKS
                        + ",lit_item_burn_ticks:"
                        + COAL_BURN_TICKS
                        + "}");
        scene.fuel(GENERATOR, 1);
        scene.context.waitFor(
                client -> {
                    if (!(client.level.getBlockEntity(GENERATOR)
                            instanceof GeneratorBlockEntity generator)) {
                        return false;
                    }
                    CompoundTag sync = generator.getUpdateTag(client.level.registryAccess());
                    long left = sync.getLongOr(FUEL_END, 0) - client.level.getGameTime();
                    return left >= COAL_BURN_TICKS + 8
                            && left < COAL_BURN_TICKS + 16
                            && sync.getIntOr(DEMAND, -1) == DEMAND_FE_PER_TICK
                            && hudText(client).contains("Fuel: 1:20");
                },
                PREVIEW_BURN_TICKS + 20);
        scene.command("tick freeze");
        try {
            scene.context.waitFor(client -> client.level.tickRateManager().isFrozen());
            scene.context.runOnClient(GeneratorHoverClientGameTest::checkBurning);
            scene.capture("f111_p05_burning");
        } finally {
            scene.command("tick unfreeze");
        }
    }

    private static void checkBurning(Minecraft client) {
        CompoundTag sync = syncTag(client, GENERATOR);
        long left = sync.getLongOr(FUEL_END, 0) - client.level.getGameTime();
        require(
                sync.getBooleanOr(BURNING, false)
                        && !sync.getBooleanOr("tripped", true)
                        && sync.getIntOr(DEMAND, -1) == DEMAND_FE_PER_TICK
                        && sync.getIntOr(SUPPLY, -1) == SUPPLY_FE_PER_TICK
                        && left >= COAL_BURN_TICKS
                        && left < COAL_BURN_TICKS + 20
                        && sync.getLongOr(FUEL_HELD, -1) == 0,
                "Burning sync has the wrong state, load or fuel end");
        requireHover(client, GENERATOR, "Burning", "Load: 180 / 200 FE/t", "Fuel: 1:20");
    }

    private static void captureOverload(Scene scene) {
        setDraw(scene, OVERLOAD_FE_PER_TICK);
        scene.world
                .getServer()
                .waitFor(server ->
                        server.overworld().getBlockEntity(GENERATOR)
                                        instanceof GeneratorBlockEntity generator
                                && generator.isTripped());
        scene.context.waitFor(client -> hudText(client).contains("Overload"));
        // The state edge may reach the client before the next network load refresh.
        scene.context.waitTicks(2 * PowerNetwork.LOAD_REFRESH_TICKS);
        scene.context.runOnClient(client -> {
            var generator = generator(client.level, GENERATOR);
            CompoundTag sync = syncTag(client, GENERATOR);
            long heldTicks = sync.getLongOr(FUEL_HELD, -1);
            require(
                    generator.isTripped()
                            && !sync.getBooleanOr(BURNING, true)
                            && sync.getIntOr(DEMAND, -1) == OVERLOAD_FE_PER_TICK
                            && sync.getIntOr(SUPPLY, -1) == SUPPLY_FE_PER_TICK
                            && sync.getLongOr(FUEL_END, -1) == 0
                            && heldTicks > 0,
                    "Overload must sync high load and a nonzero paused fuel time: " + sync);
            List<Component> lines = new ArrayList<>();
            generator.addHoverLines(lines::add, client.level.getGameTime());
            var colour = lines.get(1).getStyle().getColor();
            require(
                    lines.get(1).getString().equals("Overload")
                            && colour != null
                            && colour.getValue() == (HoverInfoProvider.FAULT_COLOUR & 0xFFFFFF),
                    "The Overload state is missing its fault colour");
            requireHover(
                    client,
                    GENERATOR,
                    "Overload",
                    "Load: 210 / 200 FE/t",
                    "Fuel: " + GeneratorBlockEntity.fuelTimeText(heldTicks));
        });
        scene.capture("f111_p05_overload");
    }

    private static void setDraw(Scene scene, int draw) {
        scene.world
                .getServer()
                .runOnServer(server ->
                        StarterLabClientGameTest.consumer(server.overworld(), LOAD)
                                .setRatedDrawFePerTick(draw));
    }

    static CompoundTag syncTag(Minecraft client, BlockPos pos) {
        return generator(client.level, pos).getUpdateTag(client.level.registryAccess());
    }

    static List<String> hoverLines(Minecraft client, BlockPos pos) {
        List<String> lines = new ArrayList<>();
        generator(client.level, pos)
                .addHoverLines(line -> lines.add(line.getString()), client.level.getGameTime());
        return List.copyOf(lines);
    }

    static void requireHover(Minecraft client, BlockPos pos, String... expected) {
        require(
                GeneratorLookClientGameTest.targets(client, pos),
                "The crosshair left the generator at " + pos);
        List<String> lines = hudText(client);
        String name = generator(client.level, pos).getBlockState().getBlock().getName().getString();
        require(
                lines.contains(name) && lines.containsAll(List.of(expected)),
                "Generator hover at " + pos + " lacks " + List.of(expected) + ": " + lines);
    }

    static List<String> hudText(Minecraft client) {
        var state = new GuiRenderState();
        HoverBoxOverlay.extract(
                new GuiGraphicsExtractor(client, state, 0, 0), client.getDeltaTracker());
        return GuiProbe.text(state).stream().map(text -> text.value()).toList();
    }
}
