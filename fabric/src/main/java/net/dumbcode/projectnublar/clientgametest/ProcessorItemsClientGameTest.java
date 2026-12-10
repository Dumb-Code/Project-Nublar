package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Panel;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ScreenTemplate.ScreenPart;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * F1.3 P9. The six Processor items in the machines tab of the creative inventory: the finished
 * machine, the max-upgraded machine and the four parts.
 *
 * <p>Code checks: the first six slots of the tab hold the six items in this order; each icon draws
 * faces and none with the missing texture; the Tanks icon is its flat sprite (D550), and in hand
 * the Tanks still draw their 3D model; every other icon draws only the Processor's block texture;
 * those five icons have different faces, the finished machine has more than any single part, and
 * the max-upgraded one has more than the finished one (its added tanks).
 *
 * <p>The picture has a template ({@link ScreenTemplate}) of the six icons only, each its own part.
 *
 * <ul>
 *   <li>{@code f13_p09_items.png}: the creative inventory, drawn large, with the machines tab open.
 *       The first six icons of the top row, from left to right:
 *       <ol>
 *         <li>the whole Fossil Processor: a tall, light grey drum on a low base with a wide, flat,
 *             dark grey cap and small blue tanks at its foot. The front with the blue screen and
 *             the console shows, as on the placed machine.
 *         <li>the same machine with more blue tanks in a row along its foot.
 *         <li>the low base alone, with a dark square on top.
 *         <li>the drum alone, with the blue screen on its front.
 *         <li>the flat dark grey cap alone.
 *         <li>a flat sprite: two small blue tanks side by side, seen from the front, each with a
 *             grey cap, a grey foot band and a short grey spout on top.
 *       </ol>
 *       None of the six shows the magenta and black missing texture, a blank slot or a flat texture
 *       sheet.
 * </ul>
 */
public final class ProcessorItemsClientGameTest implements FabricClientGameTest {
    private static final Identifier TEXTURE = Constants.modLoc("block/processor");
    private static final Identifier TANKS_SPRITE = Constants.modLoc("item/processor_tanks");
    private static final int FINISHED = 0;
    private static final int MAX_UPGRADED = 1;
    private static final int FIRST_PART = 2;
    private static final int TANKS = FIRST_PART + ProcessorMachine.TANKS;

    // The first six slots only: other machines add items to the tab after them.
    private static final List<ScreenPart> ICONS =
            List.of(
                    new ScreenPart("finished", 8, 17, 18, 18),
                    new ScreenPart("max_upgraded", 26, 17, 18, 18),
                    new ScreenPart("base", 44, 17, 18, 18),
                    new ScreenPart("body", 62, 17, 18, 18),
                    new ScreenPart("lid", 80, 17, 18, 18),
                    new ScreenPart("tanks", 98, 17, 18, 18));

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            try (Restore _ = scene.window(ProcessorScene.LARGE_ICONS)) {
                context.runOnClient(client ->
                        client.gui.setScreen(
                                new CreativeModeInventoryScreen(
                                        client.player,
                                        client.player.connection.enabledFeatures(),
                                        client.options.operatorItemsTab().get())));
                context.waitForScreen(CreativeModeInventoryScreen.class);
                context.runOnClient(client ->
                        creativeScreen(client).setSelectedTab(CreativeTabInit.MACHINES_TAB.get()));
                scene.parkMouse();
                context.waitTicks(2);
                context.runOnClient(ProcessorItemsClientGameTest::checkIcons);
                scene.captureStill("f13_p09_items", Panel.CREATIVE, ICONS);
                context.runOnClient(client -> client.gui.screen().onClose());
            }
        }
    }

    private static CreativeModeInventoryScreen creativeScreen(Minecraft client) {
        require(
                client.gui.screen() instanceof CreativeModeInventoryScreen,
                "The creative inventory is closed");
        return (CreativeModeInventoryScreen) client.gui.screen();
    }

    private static void checkIcons(Minecraft client) {
        CreativeModeInventoryScreen screen = creativeScreen(client);
        require(
                screen.getSelectedTab() == CreativeTabInit.MACHINES_TAB.get(),
                "The machines tab is not open");
        List<Item> expected = new ArrayList<>();
        expected.add(BlockInit.PROCESSOR_MACHINE.assembledItem().get());
        expected.add(BlockInit.PROCESSOR_MACHINE.maxUpgradedItem().get());
        BlockInit.PROCESSOR_MACHINE.partItems().forEach(part -> expected.add(part.get()));
        require(expected.size() == 6, "The Processor has " + expected.size() + " items, not 6");

        List<Integer> faces = new ArrayList<>();
        for (int slot = 0; slot < expected.size(); slot++) {
            ItemStack stack = screen.getMenu().getSlot(slot).getItem();
            require(stack.is(expected.get(slot)), "Slot " + slot + " of the tab holds " + stack);
            var quads = ItemQuads.of(client, stack);
            Identifier texture = slot == TANKS ? TANKS_SPRITE : TEXTURE;
            require(
                    ItemQuads.sprites(quads).equals(Set.of(texture)),
                    stack + " draws " + ItemQuads.sprites(quads) + ", not " + texture);
            if (slot != TANKS) {
                faces.add(quads.size());
            }
        }
        ItemStack tanks = screen.getMenu().getSlot(TANKS).getItem();
        var inHand = ItemQuads.of(client, tanks, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND);
        require(
                ItemQuads.sprites(inHand).equals(Set.of(TEXTURE)),
                "In hand " + tanks + " draws " + ItemQuads.sprites(inHand) + ", not its 3D model");
        int finished = faces.get(FINISHED);
        require(
                Set.copyOf(faces).size() == faces.size()
                        && faces.get(MAX_UPGRADED) > finished
                        && faces.subList(FIRST_PART, faces.size()).stream()
                                .allMatch(part -> part < finished),
                "The icons do not differ as the machine and its parts do: " + faces + " faces");
    }
}
