package net.dumbcode.projectnublar.clientgametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Checks that other popular mods still work beside Project Nublar: JEI or REI, Jade, Xaero's
 * Minimap and Carry On, and the cost of a stage. {@link OtherModsAtWorkClientGameTest} has the
 * other mods. It is opt-in: only a run that names it plays it. The jars come through {@code
 * fabric.addMods}; the system property {@value OtherModsRig#PROPERTY} names their group, and {@code
 * <group>} in the picture names is its value, or {@code none}.
 *
 * <p>Each part does the same on a vanilla object and on a Nublar object, runs only when its mod is
 * there, and keeps its failures for the end. The log has one line for each: {@code [MODS] <mod>
 * <part>} with {@code ok}, {@code FAILED <message>} or {@code not installed}, and the measured
 * facts before it. An error in the game's log that names Project Nublar fails the part in which it
 * comes.
 *
 * <p>All picture names start with {@code f18_m_<group>_}. No picture may show the magenta and black
 * missing texture.
 *
 * <ul>
 *   <li>{@code recipe_vanilla}: the recipe screen of JEI or REI with the Crafting Table: four
 *       planks in a square.
 *   <li>{@code list_incubator_base} and {@code list_warm_bulb}: the inventory with the item list at
 *       its side; the list holds the searched item.
 *   <li>{@code recipe_incubator_base}: iron ingot, furnace, iron ingot over three quartz slabs.
 *   <li>{@code recipe_warm_bulb}: glass over iron ingot, redstone dust, iron ingot over an iron
 *       ingot.
 *   <li>{@code list_chest_854}, {@code list_incubator_854}, {@code list_sequencer_854} and the same
 *       with {@code _1280}: the open screen with the item list beside it. No item of the list lies
 *       on the panel of the screen.
 *   <li>{@code jade_furnace}, {@code jade_<machine>}, {@code jade_<machine>_part_cell}, {@code
 *       jade_cow} and {@code jade_velociraptor}: Jade's box at the top with the name of the thing
 *       at the crosshair, in words, and no name with dots in it. Nublar's own box may be there too.
 *   <li>{@code xaero_map}: a map in a corner of the window with a mark for each of the six
 *       dinosaurs, the cow and the sheep; {@code xaero_no_hud}: the same place with no map.
 *   <li>{@code carry_<block>_<cell>_lifted}: after a sneaking right click with an empty hand: the
 *       block stands whole as before, or it is gone and the player holds it.
 *   <li>{@code carry_<block>_<cell>_first} and {@code ..._second}: after a right click on a free
 *       floor, and on another one: the whole block stands there. No part of it alone, and no loose
 *       item.
 *   <li>{@code cost_nothing}, {@code cost_8_furnaces_20_cows}, {@code cost_8_nublar_machines} and
 *       {@code cost_20_velociraptors}: the stage of each cost line, seen from above.
 * </ul>
 *
 * <p>The parts {@code tag_...} of Carry On run with every Nublar block in the block tag {@code
 * c:relocation_not_supported}, through a data pack of the test world only: no block may be lifted.
 */
public final class OtherModsBesideNublarClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRunOptIn(getClass())) {
            return;
        }
        // The log first: the plugins of the other mods start with the world.
        try (OtherModsLog log = new OtherModsLog();
                TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            OtherModsRig rig = new OtherModsRig(context, world, log);
            // The errors from the start of the plugins up to here belong to this part.
            rig.part("start", () -> {});
            // Before any other part, so that each run measures the same game at the same age.
            new OtherModsCostPart(rig).play();
            new OtherModsRecipePart(rig, new OtherModsViewer.Jei()).play();
            new OtherModsRecipePart(rig, new OtherModsViewer.Rei()).play();
            new OtherModsHudPart(rig).play();
            new OtherModsCarryPart(rig).play();
            OtherModsRig.requireNone(rig.failures());
        }
    }
}
