package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.DnaState;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Panel;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ScreenTemplate.ScreenPart;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/**
 * F1.3 P15. The icon of a Dilophosaurus DNA tube, between the icon of a T. rex tube and the one of
 * an unidentified tube.
 *
 * <p>Code checks: the T. rex tube and the Dilophosaurus tube draw the full tube and the overlay of
 * their own species; the unidentified tube, which also holds Dilophosaurus DNA, draws the full tube
 * with no overlay; no icon draws the missing texture.
 *
 * <p>The picture has a template ({@link ScreenTemplate}) of the three slots, each its own part.
 *
 * <ul>
 *   <li>{@code f13_p15_tube_icons.png}: the vanilla survival inventory, drawn large. The first
 *       three slots of the top row of the main inventory (under the player and the 2 x 2 crafting
 *       grid) hold three filled test tubes: the same dark blue stopper and the same glass with red
 *       and yellow DNA. On the first tube lies a small mark of a T. rex. On the second tube lies a
 *       different small mark, of a Dilophosaurus. The third tube is plain. No slot shows the
 *       magenta and black missing texture.
 * </ul>
 */
public final class TubeIconsClientGameTest implements FabricClientGameTest {
    private static final int REX_SLOT = 9;
    private static final int DILOPHOSAURUS_SLOT = 10;
    private static final int UNIDENTIFIED_SLOT = 11;
    private static final List<ScreenPart> ICONS =
            List.of(
                    new ScreenPart("t_rex", 7, 83, 18, 18),
                    new ScreenPart("dilophosaurus", 25, 83, 18, 18),
                    new ScreenPart("unidentified", 43, 83, 18, 18));
    private static final Identifier FULL_TUBE = Constants.modLoc("item/test_tube_full");

    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientGameTestSelection.shouldRun(getClass())) {
            checkIcons(context);
        }
        // This is the last entrypoint that compares templates, so it makes the last report, also
        // when the selection leaves its own world out. A class that compares templates and is
        // appended later in fabric.mod.json must take over the last report.
        ClientGameTestScreenshots.reportLastMismatches(context);
    }

    private static void checkIcons(ClientGameTestContext context) {
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            // A creative player has no plain inventory screen.
            scene.command("gamemode survival @p");
            context.waitFor(client -> client.gameMode.getPlayerMode() == GameType.SURVIVAL);
            scene.give(
                    Map.of(
                            REX_SLOT,
                            tube(EntityInit.TYRANNOSAURUS_REX.get(), DnaState.IDENTIFIED),
                            DILOPHOSAURUS_SLOT,
                            tube(EntityInit.DILOPHOSAURUS.get(), DnaState.IDENTIFIED),
                            UNIDENTIFIED_SLOT,
                            tube(EntityInit.DILOPHOSAURUS.get(), DnaState.UNIDENTIFIED)));
            try (Restore _ = scene.window(ProcessorScene.LARGE_ICONS)) {
                context.runOnClient(
                        client -> client.gui.setScreen(new InventoryScreen(client.player)));
                context.waitForScreen(InventoryScreen.class);
                scene.parkMouse();
                context.waitTicks(2);
                context.runOnClient(client -> {
                    require(
                            client.gui.screen() instanceof InventoryScreen,
                            "The inventory screen is closed");
                    requireIcon(client, REX_SLOT, Set.of(FULL_TUBE, overlay("tyrannosaurus_rex")));
                    requireIcon(
                            client,
                            DILOPHOSAURUS_SLOT,
                            Set.of(FULL_TUBE, overlay("dilophosaurus")));
                    requireIcon(client, UNIDENTIFIED_SLOT, Set.of(FULL_TUBE));
                });
                scene.captureStill("f13_p15_tube_icons", Panel.INVENTORY, ICONS);
                context.runOnClient(client -> client.gui.screen().onClose());
            }
        }
    }

    private static ItemStack tube(EntityType<?> species, DnaState state) {
        DNAData sample = new DNAData();
        sample.setEntityType(species);
        sample.setDnaPercentage(0.345);
        sample.setSource(state == DnaState.UNIDENTIFIED ? DnaSource.AMBER : DnaSource.FOSSIL);
        sample.setState(state);
        ItemStack stack = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        sample.saveTo(stack);
        return stack;
    }

    private static Identifier overlay(String species) {
        return Constants.modLoc("item/dino_overlay/" + species);
    }

    private static void requireIcon(Minecraft client, int slot, Set<Identifier> expected) {
        ItemStack tube = client.player.getInventory().getItem(slot);
        require(tube.is(ItemInit.TEST_TUBE_ITEM.get()), "No tube in inventory slot " + slot);
        Set<Identifier> drawn = ItemQuads.sprites(ItemQuads.of(client, tube));
        require(drawn.equals(expected), "Slot " + slot + " draws " + drawn + ", not " + expected);
    }
}
