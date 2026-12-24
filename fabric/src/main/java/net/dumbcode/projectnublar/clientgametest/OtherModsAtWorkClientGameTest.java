package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * The second half of {@link OtherModsBesideNublarClientGameTest}, with the same rules, the same log
 * lines and the same start of the picture names: Mouse Tweaks, Inventory Profiles Next, the mods
 * that change a tooltip, Veinminer, Tom's Storage, the mods that change how the world is drawn, and
 * the mods that change the server. It is opt-in too.
 *
 * <p>All picture names start with {@code f18_m_<group>_}. No picture may show the magenta and black
 * missing texture.
 *
 * <ul>
 *   <li>{@code tweaks_chest}: a chest with cobblestone, dirt and sand in it, and none of the three
 *       in the inventory.
 *   <li>{@code tweaks_<machine>}: the machine's screen (for the Sequencer with the pop-up of its
 *       sugar slot) with cobblestone, dirt and sand in the inventory only.
 *   <li>{@code sort_chest}: a chest whose cobblestone is one stack of 22.
 *   <li>{@code sort_<machine>}: the machine's screen with its own items where they were.
 *   <li>{@code buttons_chest} and {@code buttons_<machine>}: the small buttons of Inventory
 *       Profiles Next on the screen; none lies on a slot.
 *   <li>{@code button_<screen>_<number>}: the screen after a click on that button. On the Incubator
 *       the three eggs lie where they were.
 *   <li>{@code tip_<screen>_<part>_<slot>}: the text of a slot, whole and readable. For an egg on
 *       the bed of the Incubator it has a percent and a time.
 *   <li>{@code toms_<block>}: the terminal of Tom's Storage; its list has only items that the block
 *       gives to a pipe.
 *   <li>{@code glass_alone} and {@code glass_beside_incubator}: a wall of nine glass blocks before
 *       a blue wall, one large pane with a frame at the outer edge only, without and with an
 *       Incubator at its side.
 *   <li>{@code torch_<thing>_empty} and {@code torch_<thing>_day}: the empty stage by day, and the
 *       same with a stone, a cow, an Incubator or a Velociraptor on it.
 *   <li>{@code torch_<thing>_off} and {@code torch_<thing>_on}: the same thing at midnight, dark,
 *       and lit by a torch in the player's hand.
 *   <li>{@code no_<animal>} and {@code look_<animal>}: a light blue wall, and the same with the
 *       whole animal before it, in its own colours.
 *   <li>{@code sodium_settings} and {@code sodium_page_<number>}: the video settings of Sodium, and
 *       each page of each mod in them, with text on it.
 *   <li>{@code herd}: Gallimimus and cows spread over the flat stage.
 *   <li>{@code flight} and {@code village}: new land and a vanilla village from above, with no hole
 *       in the ground.
 * </ul>
 */
public final class OtherModsAtWorkClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRunOptIn(getClass())) {
            return;
        }
        List<String> failures = new ArrayList<>();
        try (OtherModsLog log = new OtherModsLog()) {
            try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
                OtherModsRig rig = new OtherModsRig(context, world, log);
                rig.part("start", () -> {});
                new OtherModsInventoryPart(rig).play();
                new OtherModsBlockPart(rig).play();
                new OtherModsLookPart(rig).play();
                OtherModsWorldPart.herd(rig);
                failures.addAll(rig.failures());
            }
            // The flight needs a world of its own.
            failures.addAll(OtherModsWorldPart.flight(context, log));
        }
        OtherModsRig.requireNone(failures);
    }
}
