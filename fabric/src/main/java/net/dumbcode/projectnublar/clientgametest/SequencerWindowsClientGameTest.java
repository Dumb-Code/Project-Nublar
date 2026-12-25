package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe.DrawnText;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gui.widget.CentredSlider;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * The keys that close a window of the Sequencer's screen, and the tooltip of a row that the
 * keyboard reached (F1.14 scene S3; audits 63 and 843).
 *
 * <p>For each of the four windows, one press of Esc closes the window and the screen stays; the
 * second press closes the screen. The test does the same with the inventory key, bound to Space,
 * which also moves and picks in the lists of the game. In the animal picker Enter and the mouse
 * still pick.
 *
 * <ul>
 *   <li>{@code f114_window_slot}: the pop-up of the drive slot with the player's inventory over the
 *       Sequence tab.
 *   <li>{@code f114_window_picker}: the list "Pick a donor" beside the donor rows.
 *   <li>{@code f114_window_gene}: the card of the gene Thirst with its slider over the Advanced
 *       view.
 *   <li>{@code f114_window_inspect}: the large animal with "Back" at the top left, and no donor
 *       rows.
 *   <li>{@code f114_donor_name_tip}: the row of the donor "Elder Guardian" has the focus and shows
 *       its name cut, with three points. The tooltip right over or under the row has the whole name
 *       and lies inside the window.
 * </ul>
 */
public final class SequencerWindowsClientGameTest implements FabricClientGameTest {
    private static final EntityType<?> LONG_NAMED = EntityTypes.ELDER_GUARDIAN;

    /**
     * The donors in the order of the animal picker, which sorts them by name: Camel, Cow, Turtle,
     * Wolf. Only the Camel gives Thirst, so its full sample opens the card of that gene.
     */
    private static final List<EntityType<?>> ON_THE_DRIVE =
            List.of(EntityTypes.CAMEL, EntityTypes.COW, EntityTypes.TURTLE, EntityTypes.WOLF);

    /** The donor in the mix, whose row in the picker takes no pick. */
    private static final EntityType<?> IN_THE_MIX = EntityTypes.TURTLE;

    /** The rows that Enter and the mouse pick: the Cow and the Camel. */
    private static final int ENTER_ROW = 1;

    private static final int MOUSE_ROW = 0;
    private static final int DONOR_SHARE = 10;

    /** The donor rows: the base, then the donors, then "+ Add donor". */
    private static final int ADD_ROW = 2;

    private static final int MOST_TABS = 40;

    /** The frame of a tooltip reaches this far out from its text. */
    private static final int BORDER = 4;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            Playtest test = new Playtest(context, world);
            try (Restore _ = test.scene.reducedMotion();
                    Restore _ = test.scene.window(Playtest.WIDE)) {
                var base = EntityInit.BRACHIOSAURUS.get();
                DriveData drive =
                        Playtest.sample(
                                Playtest.driveWith(ON_THE_DRIVE.toArray(EntityType<?>[]::new)),
                                base,
                                1.0);
                test.place(drive, Playtest.genome(base, LONG_NAMED, DONOR_SHARE));
                for (Window window : Window.values()) {
                    closeWith(test, window, GLFW.GLFW_KEY_ESCAPE, true);
                }
                nameTip(test);
                try (Restore _ = inventoryKeyOnSpace(context)) {
                    for (Window window : Window.values()) {
                        closeWith(test, window, GLFW.GLFW_KEY_SPACE, false);
                    }
                    // The server takes a pick only when each donor is on the drive.
                    test.load(drive, Playtest.genome(base, IN_THE_MIX, DONOR_SHARE));
                    pickWithEnterAndMouse(test);
                }
            }
        }
    }

    /** The four windows that lie over a page of the screen. */
    private enum Window {
        SLOT {
            @Override
            void open(Playtest test) {
                test.open();
                new SequencerPlayer(new PlayerInput(test.context, test.world))
                        .openPopup(menu -> menu.storageDisplaySlot);
            }

            @Override
            boolean isOpen(Minecraft client) {
                return SequencerPlayer.showsPopup(client);
            }
        },
        PICKER {
            @Override
            void open(Playtest test) {
                test.openEdit();
                test.addDonor(ADD_ROW);
            }

            @Override
            boolean isOpen(Minecraft client) {
                return Playtest.frame(client).hasText("Pick a donor");
            }
        },
        GENE {
            @Override
            void open(Playtest test) {
                test.openEdit();
                test.named("Advanced");
                test.gene(GeneInit.THIRST.get());
            }

            @Override
            boolean isOpen(Minecraft client) {
                return !Playtest.widgets(client, CentredSlider.class).isEmpty();
            }
        },
        INSPECT {
            @Override
            void open(Playtest test) {
                test.openEdit();
                test.click(test.box("PreviewInspectButton"));
            }

            @Override
            boolean isOpen(Minecraft client) {
                var frame = Playtest.frame(client);
                return frame.hasText("Back") && !frame.hasText("DNA mix");
            }
        };

        /** Opens the screen and then the window, as a player does with the mouse. */
        abstract void open(Playtest test);

        /** Returns true while the frame shows the window. Client thread only. */
        abstract boolean isOpen(Minecraft client);
    }

    private static void closeWith(Playtest test, Window window, int key, boolean picture) {
        String what = window + " and the key " + key;
        window.open(test);
        test.context.waitFor(window::isOpen);
        if (picture) {
            test.capture("f114_window_" + window.name().toLowerCase(Locale.ROOT));
        }
        var screen = test.context.computeOnClient(Playtest::screen);
        press(test, key);
        test.context.runOnClient(client -> {
            require(client.gui.screen() == screen, "The first press closed the screen: " + what);
            require(!window.isOpen(client), "The first press left the window open: " + what);
        });
        press(test, key);
        test.context.runOnClient(client ->
                require(
                        client.gui.screen() == null,
                        "The second press left the screen open: " + what));
    }

    private static void press(Playtest test, int key) {
        test.context.getInput().pressKey(key);
        test.fixture.sync();
    }

    private static Restore inventoryKeyOnSpace(ClientGameTestContext context) {
        var before =
                context.computeOnClient(client ->
                        InputConstants.getKey(client.options.keyInventory.saveString()));
        bindInventory(context, InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_SPACE));
        return () -> bindInventory(context, before);
    }

    private static void bindInventory(ClientGameTestContext context, InputConstants.Key key) {
        context.runOnClient(client -> {
            client.options.keyInventory.setKey(key);
            KeyMapping.resetMapping();
        });
    }

    /** With the inventory key on Space, Enter picks the row of the keys and a click its own row. */
    private static void pickWithEnterAndMouse(Playtest test) {
        Window.PICKER.open(test);
        test.context.waitFor(Window.PICKER::isOpen);
        // No row has the keys at first, so the first press goes to the row at the top.
        for (int row = 0; row <= ENTER_ROW; row++) {
            press(test, GLFW.GLFW_KEY_DOWN);
        }
        press(test, GLFW.GLFW_KEY_ENTER);
        test.context.waitFor(client -> !Window.PICKER.isOpen(client));
        test.syncGenome(hasDonors(IN_THE_MIX, ON_THE_DRIVE.get(ENTER_ROW)));

        test.addDonor(ADD_ROW + 1);
        test.context.waitFor(Window.PICKER::isOpen);
        test.clickPickerRow(MOUSE_ROW);
        test.syncGenome(
                hasDonors(IN_THE_MIX, ON_THE_DRIVE.get(ENTER_ROW), ON_THE_DRIVE.get(MOUSE_ROW)));
        test.close();
    }

    /** Accepts a genome with exactly these donors. */
    private static Predicate<DinoData> hasDonors(EntityType<?>... donors) {
        Set<EntityType<?>> wanted = Set.of(donors);
        return genome ->
                genome.getEntityPercentages().keySet().stream()
                        .map(DinoData.EntityInfo::type)
                        .collect(Collectors.toSet())
                        .equals(wanted);
    }

    /** Audit 843: Tab goes to the row whose name is cut, and the tooltip has the whole name. */
    private static void nameTip(Playtest test) {
        String name = LONG_NAMED.getDescription().getString();
        test.openEdit();
        test.fixture.pointAtGui(SequencerPlayer.AWAY.x(), SequencerPlayer.AWAY.y());
        test.context.waitTick();
        test.context.runOnClient(client ->
                require(tip(client, name) == null, "The whole name shows without the focus"));
        int tabs = 0;
        while (test.context.computeOnClient(client -> tip(client, name)) == null) {
            require(tabs < MOST_TABS, "Tab never shows the whole name " + name);
            press(test, GLFW.GLFW_KEY_TAB);
            tabs++;
        }
        test.context.runOnClient(client -> {
            var screen = Playtest.screen(client);
            var focused = screen.getFocused();
            require(
                    focused != null
                            && focused.getClass().getSimpleName().equals("DonorRowWidget"),
                    "The name shows with the focus on " + focused);
            DrawnText tip = tip(client, name);
            var row = focused.getRectangle();
            require(
                    tip.x() >= BORDER
                            && tip.y() >= BORDER
                            && tip.x() + client.font.width(tip.value()) <= screen.width - BORDER
                            && tip.y() + client.font.lineHeight <= screen.height - BORDER,
                    "The tooltip leaves the window: " + tip);
            require(
                    tip.y() >= row.bottom() || tip.y() + client.font.lineHeight <= row.top(),
                    "The tooltip " + tip + " covers its row " + row);
        });
        test.fixture.capture("f114_donor_name_tip");
        press(test, GLFW.GLFW_KEY_TAB);
        test.context.runOnClient(client ->
                require(tip(client, name) == null, "The tooltip stays when the focus leaves"));
        test.close();
    }

    /** Returns the drawn line that starts with the whole name, or null. Client thread only. */
    private static @Nullable DrawnText tip(Minecraft client, String name) {
        return Playtest.frame(client).texts().stream()
                .filter(line -> line.value().startsWith(name))
                .findFirst()
                .orElse(null);
    }
}
