package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.SPOT;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.note;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.OtherModsRig.Panel;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/** The item list and the recipe screen of JEI or REI. GameTest thread only. */
final class OtherModsRecipePart {
    /** The windows of the check, each with the scale that the game picks for it. */
    private static final List<WindowSize> WINDOWS =
            List.of(new WindowSize(854, 480, 2), new WindowSize(1280, 960, 4));

    private static final String IRON = "minecraft:iron_ingot";
    private static final String QUARTZ = "minecraft:quartz_slab";
    private static final String PLANKS = "minecraft:oak_planks";
    private static final List<List<String>> INCUBATOR_BASE =
            List.of(List.of(IRON, "minecraft:furnace", IRON), List.of(QUARTZ, QUARTZ, QUARTZ));
    private static final List<List<String>> WARM_BULB =
            List.of(
                    List.of("", "minecraft:glass", ""),
                    List.of(IRON, "minecraft:redstone", IRON),
                    List.of("", IRON, ""));
    private static final List<List<String>> CRAFTING_TABLE =
            List.of(List.of(PLANKS, PLANKS), List.of(PLANKS, PLANKS));

    /** Plugins start on the join and may need many seconds on a slow machine. */
    private static final int START_TICKS = 1200;

    private static final int SCREEN_TICKS = 100;

    /** A quarter of the narrowest entry of a list, so no entry falls between two places. */
    private static final int SWEEP_STEP = 4;

    /** The first hotbar slot: no sort button moves it. */
    private static final int HOTBAR = 0;

    private final OtherModsRig rig;
    private final OtherModsViewer viewer;

    OtherModsRecipePart(OtherModsRig rig, OtherModsViewer viewer) {
        this.rig = rig;
        this.viewer = viewer;
    }

    /** Plays the parts of one viewer. */
    void play() {
        List<String> mod = List.of(this.viewer.mod());
        this.rig.part(mod, "plugins", this::plugins);
        this.rig.part(mod, "recipe_vanilla", this::vanillaRecipe);
        this.rig.part(
                mod,
                "recipe_incubator_base",
                () -> listRecipe("Incubator Base", "incubator_base", INCUBATOR_BASE, true));
        this.rig.part(
                mod,
                "recipe_warm_bulb",
                () -> listRecipe("Warm Bulb", "warm_bulb", WARM_BULB, false));
        for (OtherModsThing thing :
                List.of(OtherModsThing.CHEST, OtherModsThing.INCUBATOR, OtherModsThing.SEQUENCER)) {
            this.rig.part(mod, "list_beside_" + thing.label(), () -> beside(thing));
        }
    }

    // The list.

    private void plugins() {
        this.rig.context.waitFor(client -> this.viewer.isReady(), START_TICKS);
        // Errors of the start are in the log by now; the rig fails this part for those with Nublar.
        this.rig.context.runOnClient(client -> this.viewer.chooseDefaults());
        Set<String> known = this.rig.context.computeOnClient(client -> this.viewer.knownItems());
        Set<String> expected =
                this.rig.context.computeOnClient(client -> {
                    CreativeModeTabs.tryRebuildTabContents(
                            client.player.connection.enabledFeatures(),
                            false,
                            client.level.registryAccess());
                    return tabItems();
                });
        Set<String> missing = new TreeSet<>(expected);
        missing.removeAll(known);
        long nublar = known.stream().filter(id -> id.startsWith(Constants.MODID + ":")).count();
        note(
                "{} knows {} items, {} of them Nublar's; Nublar's tabs hold {}",
                this.viewer.mod(),
                known.size(),
                nublar,
                expected.size());
        this.rig.check(!expected.isEmpty(), "Nublar's creative tabs are empty");
        this.rig.check(missing.isEmpty(), "the list lacks " + missing);
    }

    private static Set<String> tabItems() {
        Set<String> ids = new TreeSet<>();
        for (CreativeModeTab tab : BuiltInRegistries.CREATIVE_MODE_TAB) {
            var key = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
            if (key != null && key.getNamespace().equals(Constants.MODID)) {
                tab.getDisplayItems().forEach(stack -> ids.add(OtherModsThing.id(stack)));
            }
        }
        return ids;
    }

    // The recipes.

    /** Presses the recipe key over an item in the player's own inventory. */
    private void vanillaRecipe() {
        try (Restore _ = this.rig.window(OtherModsRig.WINDOW)) {
            this.rig.input.give(Map.of(HOTBAR, new ItemStack(Items.CRAFTING_TABLE)));
            openInventory();
            this.rig.input.pointAtSlot(this.rig.input.inventorySlot(HOTBAR));
            this.rig.context.waitTicks(2);
            this.rig.context.getInput().pressKey(GLFW.GLFW_KEY_R);
            showsRecipe("minecraft:crafting_table", CRAFTING_TABLE, "recipe_vanilla");
        }
    }

    /** Searches an item of Nublar in the list and opens its recipe with the key or with a click. */
    private void listRecipe(
            String words, String item, List<List<String>> pattern, boolean isByKey) {
        try (Restore _ = this.rig.window(OtherModsRig.WINDOW)) {
            openInventory();
            this.rig.context.runOnClient(client -> this.viewer.search(words));
            this.rig.context.waitTicks(OtherModsRig.ANSWER_TICKS);
            String id = Constants.MODID + ":" + item;
            GuiPoint place =
                    list().entrySet().stream()
                            .filter(entry -> entry.getValue().equals(id))
                            .map(Map.Entry::getKey)
                            .findFirst()
                            .orElseThrow(() ->
                                    new IllegalStateException(
                                            "The list shows no " + id + " for \"" + words + "\""));
            this.rig.picture("list_" + item);
            this.rig.input.pointAtGui(place.x(), place.y());
            this.rig.context.waitTicks(2);
            if (isByKey) {
                this.rig.context.getInput().pressKey(GLFW.GLFW_KEY_R);
            } else {
                this.rig.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            }
            showsRecipe(id, pattern, "recipe_" + item);
        } finally {
            this.rig.context.runOnClient(client -> this.viewer.search(""));
        }
    }

    private void openInventory() {
        this.rig.context.waitFor(client -> this.viewer.isReady(), START_TICKS);
        this.rig.context.runOnClient(client -> this.viewer.chooseDefaults());
        this.rig.input.openInventory();
        this.rig.context.waitTicks(OtherModsRig.ANSWER_TICKS);
    }

    private Map<GuiPoint, String> list() {
        return this.rig.sweep(SWEEP_STEP, client -> this.viewer.listItemAtMouse());
    }

    private void showsRecipe(String id, List<List<String>> pattern, String picture) {
        this.rig.input.parkMouse();
        try {
            this.rig.context.waitFor(this.viewer::showsRecipes, SCREEN_TICKS);
        } catch (AssertionError timeout) {
            this.rig.picture(picture);
            throw new IllegalStateException(
                    "No recipe screen for " + id + "; open is \"" + this.rig.screenName() + "\"",
                    timeout);
        }
        this.rig.context.waitTicks(OtherModsRig.ANSWER_TICKS);
        this.rig.picture(picture);
        List<OtherModsViewer.Recipe> shown = this.rig.context.computeOnClient(this.viewer::recipes);
        shown.forEach(recipe -> note("{} shows {}", this.viewer.mod(), recipe.describe()));
        this.rig.check(
                shown.stream().anyMatch(recipe -> recipe.id().contains(id)),
                "the page has no recipe with the id " + id);
        this.rig.check(
                shown.stream()
                        .filter(recipe -> recipe.id().contains(id))
                        .anyMatch(recipe -> recipe.matches(pattern)),
                "the grid of " + id + " is not " + pattern);
        this.rig.context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        this.rig.context.waitTicks(OtherModsRig.ANSWER_TICKS);
        this.rig.check(
                !this.rig.context.computeOnClient(this.viewer::showsRecipes),
                "Escape does not close the recipe screen");
    }

    // The list beside a screen.

    private void beside(OtherModsThing thing) {
        this.rig.place(thing, SPOT, true);
        for (WindowSize size : WINDOWS) {
            try (Restore _ = this.rig.window(size)) {
                this.rig.context.runOnClient(client -> {
                    int auto = client.getWindow().calculateScale(0, client.isEnforceUnicode());
                    require(auto == size.scale(), "The game picks scale " + auto + " for " + size);
                });
                this.rig.open(thing, SPOT);
                this.rig.context.runOnClient(client -> this.viewer.search(""));
                this.rig.context.waitTicks(OtherModsRig.ANSWER_TICKS);
                Panel panel = this.rig.panel();
                Set<GuiPoint> list = list().keySet();
                long covered = list.stream().filter(panel::contains).count();
                String where = thing.label() + " at " + size.width() + " x " + size.height();
                note(
                        "{} list beside the {}: panel {}, list {}, {}",
                        this.viewer.mod(),
                        where,
                        panel,
                        box(list).map(Panel::toString).orElse("not shown"),
                        covered == 0 ? "no overlap" : "OVERLAP at " + covered + " places");
                this.rig.check(covered == 0, "the list lies on the panel of the " + where);
                this.rig.picture("list_" + thing.label() + "_" + size.width());
                this.rig.closeScreens();
            }
        }
    }

    private static Optional<Panel> box(Set<GuiPoint> points) {
        if (points.isEmpty()) {
            return Optional.empty();
        }
        int left = points.stream().mapToInt(GuiPoint::x).min().orElseThrow();
        int top = points.stream().mapToInt(GuiPoint::y).min().orElseThrow();
        int right = points.stream().mapToInt(GuiPoint::x).max().orElseThrow();
        int bottom = points.stream().mapToInt(GuiPoint::y).max().orElseThrow();
        return Optional.of(new Panel(left, top, right - left, bottom - top));
    }
}
