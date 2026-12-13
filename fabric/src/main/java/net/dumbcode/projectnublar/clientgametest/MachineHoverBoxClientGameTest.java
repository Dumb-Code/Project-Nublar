package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import net.dumbcode.projectnublar.client.machine.HoverBoxOverlay;
import net.dumbcode.projectnublar.client.machine.MachineSprites;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.UpgradeKind;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.TiledBlitRenderState;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * P6. The five-tick look delay, the live hover readout and its client config switch.
 * <p>
 * {@code f110_p06_working}: “Working NN %” and the chip tier inside the Nublar hover frame.
 * {@code f110_p06_no_power}: “No power” inside the same nine-sliced frame, with intact corners.
 * {@code f110_p06_disabled}: the same targeted machine with no hover box near the crosshair.
 */
public final class MachineHoverBoxClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            fixture.assemble();
            ModConfigSpec.BooleanValue setting = context.computeOnClient(
                    client -> configValue("hover_box", "enabled"));
            boolean before = context.computeOnClient(client -> setting.get());
            try {
                context.runOnClient(client -> setting.set(true));
                exerciseHover(fixture, setting);
            } finally {
                context.runOnClient(client -> setting.set(before));
            }
        }
    }

    private static void exerciseHover(Fixture fixture, ModConfigSpec.BooleanValue setting) {
        fixture.change(machine -> {
            machine.setItem(TestMachine.SLOT_CHIP,
                    new ItemStack(ItemInit.IRON_COMPUTER_CHIP.get()));
            machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE));
            machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
        });
        ClientGameTestContext context = fixture.context;
        context.getInput().lookAt(Fixture.MASTER.above());
        context.waitFor(client -> isLookingAtTop(client)
                && client.level.getBlockEntity(Fixture.MASTER)
                        instanceof TestMachineBlockEntity machine
                && machine.isActive(), 20);
        context.runOnClient(MachineHoverBoxClientGameTest::checkDelay);
        context.waitFor(client -> GuiProbe.text(extractHud(client)).stream()
                .anyMatch(text -> text.value().matches("Working [1-9][0-9]? %")), 20);
        context.runOnClient(client -> {
            GuiRenderState state = checkFrame(client, extractHud(client));
            String chip = Component.translatable(
                    MachineBlockEntity.UPGRADE_TIER_KEY,
                    Component.translatable(UpgradeKind.CHIP.translationKey()), 1).getString();
            require(GuiProbe.text(state).stream().anyMatch(text -> text.value().equals(chip))
                            && GuiProbe.text(state).stream().anyMatch(text ->
                                    text.value().matches("Working [1-9][0-9]? %")),
                    "The hover box did not draw a working percentage and the synced chip tier");
        });
        fixture.capture("f110_p06_working");

        fixture.change(machine -> machine.getEnergyStorage().setEnergy(0));
        context.waitFor(client -> hasText(extract(client),
                Component.translatable(MachineIssue.NO_POWER.translationKey()).getString()), MachineBlockEntity.POWER_STALL_GRACE_TICKS + 20);
        context.runOnClient(client -> checkFrame(client, extractHud(client)));
        fixture.capture("f110_p06_no_power");

        context.runOnClient(client -> setting.set(false));
        context.waitTick();
        context.runOnClient(client -> {
            require(isLookingAtTop(client) && !NublarConfig.hoverBoxEnabled(),
                    "The off check must still target the upper machine cell");
            checkHidden(client);
            require(!GuiProbe.hasSprite(client, extractHud(client), MachineSprites.HOVER_BOX),
                    "The HUD draws the hover box while switched off");
        });
        fixture.capture("f110_p06_disabled");
    }

    private static void checkDelay(Minecraft client) {
        // Freeze the hit for exactly five calls so camera and packet timing cannot skip tick four.
        var hit = client.hitResult;
        try {
            client.hitResult = null;
            HoverBoxOverlay.clientTick(client);
            client.hitResult = hit;
            for (int tick = 1; tick <= 4; tick++) {
                HoverBoxOverlay.clientTick(client);
                checkHidden(client);
            }
            HoverBoxOverlay.clientTick(client);
            checkFrame(client, extract(client));
        } finally {
            client.hitResult = hit;
        }
    }

    private static GuiRenderState checkFrame(Minecraft client, GuiRenderState state) {
        require(isLookingAtTop(client), "The crosshair left the upper machine cell");
        int corners = GuiProbe.blits(client, state, MachineSprites.HOVER_BOX).size();
        int tiled = tiledFramePieces(client, state);
        require(corners == 4 && tiled == 5,
                "Expected four hover frame corners and five tiled pieces, found "
                        + corners + " corners and " + tiled + " tiled pieces");
        String name = Fixture.machine(client.level, Fixture.MASTER).getDisplayName().getString();
        require(hasText(state, name), "The hover frame is missing the machine name " + name);
        return state;
    }

    // With this sprite's tiled interior, 26.2 submits the four edges and centre separately
    // from the ordinary atlas blits that draw the corners.
    private static int tiledFramePieces(Minecraft client, GuiRenderState state) {
        var atlas = client.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI);
        var sprite = atlas.getSprite(MachineSprites.HOVER_BOX);
        int[] count = {0};
        state.forEachElement(element -> {
            if (element instanceof TiledBlitRenderState tile
                    && tile.textureSetup().texure0() == atlas.getTextureView()
                    && tile.u0() >= sprite.getU0() && tile.u1() <= sprite.getU1()
                    && tile.v0() >= sprite.getV0() && tile.v1() <= sprite.getV1()) {
                count[0]++;
            }
        }, GuiRenderState.TraverseRange.ALL);
        return count[0];
    }

    private static void checkHidden(Minecraft client) {
        GuiRenderState state = extract(client);
        require(!GuiProbe.hasSprite(client, state, MachineSprites.HOVER_BOX)
                        && tiledFramePieces(client, state) == 0 && GuiProbe.text(state).isEmpty(),
                "The hover box drew during the look delay or while switched off");
    }

    private static boolean hasText(GuiRenderState state, String expected) {
        return GuiProbe.text(state).stream().anyMatch(text -> text.value().equals(expected));
    }

    private static GuiRenderState extract(Minecraft client) {
        GuiRenderState state = new GuiRenderState();
        HoverBoxOverlay.extract(new GuiGraphicsExtractor(client, state, 0, 0),
                client.getDeltaTracker());
        return state;
    }

    private static GuiRenderState extractHud(Minecraft client) {
        GuiRenderState state = new GuiRenderState();
        client.gui.hud.extractRenderState(new GuiGraphicsExtractor(client, state, 0, 0),
                client.getDeltaTracker());
        return state;
    }

    private static boolean isLookingAtTop(Minecraft client) {
        return client.hitResult instanceof BlockHitResult hit
                && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                && hit.getBlockPos().equals(Fixture.MASTER.above());
    }

    static <T extends ModConfigSpec.ConfigValue<?>> T configValue(String section, String key) {
        return NublarConfig.CLIENT_SPEC.getValues().get(List.of(section, key));
    }
}
