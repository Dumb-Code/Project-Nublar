package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * A mod with a list of all items and a screen of their recipes, read through its own classes by
 * name. Client thread only.
 */
sealed interface OtherModsViewer {
    /** Returns the mod's id. */
    String mod();

    /** Returns true when the plugins of the mod have run and the list has items. */
    boolean isReady();

    /** Makes the choices that the mod asks a new player for. */
    void chooseDefaults();

    /** Sets the text of the search field. */
    void search(String text);

    /** Returns the ids of every item that the mod knows, whatever the search field holds. */
    Set<String> knownItems();

    /** Returns the id of the item in the list under the mouse. */
    Optional<String> listItemAtMouse();

    /** Returns true when the open screen is the mod's recipe screen. */
    boolean showsRecipes(Minecraft client);

    /** Returns the recipes on the page of the open recipe screen. */
    List<Recipe> recipes(Minecraft client);

    /**
     * One recipe on a page.
     *
     * @param id the recipe's id
     * @param grid the ids that each input cell can show, by {@code row,column} from the first used
     *     row and column; empty cells are not there
     */
    record Recipe(String id, Map<String, Set<String>> grid) {
        /** Returns true when the used cells and an item of each are the ones of the pattern. */
        boolean matches(List<List<String>> rows) {
            int cells = 0;
            for (int row = 0; row < rows.size(); row++) {
                for (int column = 0; column < rows.get(row).size(); column++) {
                    String item = rows.get(row).get(column);
                    if (!item.isEmpty()) {
                        cells++;
                        if (!this.grid.getOrDefault(row + "," + column, Set.of()).contains(item)) {
                            return false;
                        }
                    }
                }
            }
            return cells == this.grid.size();
        }

        /** Returns the cells with at most two items of each, for the log. */
        String describe() {
            Map<String, String> shown = new TreeMap<>();
            this.grid.forEach((cell, items) ->
                    shown.put(
                            cell,
                            items.stream().limit(2).toList()
                                    + (items.size() > 2 ? " of " + items.size() : "")));
            return this.id + " " + shown;
        }
    }

    /** One input slot that shows an item, at its place on the screen. */
    record Input(int x, int y, Set<String> items) {
        private static final int SLOT_PIXELS = 18;

        static Map<String, Set<String>> grid(List<Input> inputs) {
            int left = inputs.stream().mapToInt(Input::x).min().orElse(0);
            int top = inputs.stream().mapToInt(Input::y).min().orElse(0);
            Map<String, Set<String>> grid = new TreeMap<>();
            for (Input input : inputs) {
                int row = Math.round((input.y - top) / (float) SLOT_PIXELS);
                int column = Math.round((input.x - left) / (float) SLOT_PIXELS);
                grid.put(row + "," + column, input.items);
            }
            return grid;
        }
    }

    /** Just Enough Items 30. */
    record Jei() implements OtherModsViewer {
        private static final String INTERNAL = "mezz.jei.common.Internal";
        private static final String RECIPES = "mezz.jei.gui.recipes.RecipesGui";

        @Override
        public String mod() {
            return "jei";
        }

        private static Optional<?> runtime() {
            return (Optional<?>) OtherModsApi.callStatic(INTERNAL, "getOptionalJeiRuntime");
        }

        private static Object part(String getter) {
            Optional<?> runtime = runtime();
            require(runtime.isPresent(), "JEI has not started");
            return OtherModsApi.call(runtime.get(), getter);
        }

        @Override
        public boolean isReady() {
            return runtime().isPresent() && !knownItems().isEmpty();
        }

        @Override
        public void chooseDefaults() {
            // JEI asks nothing.
        }

        @Override
        public void search(String text) {
            OtherModsApi.call(part("getIngredientFilter"), "setFilterText", text);
        }

        @Override
        public Set<String> knownItems() {
            var stacks =
                    (Iterable<?>)
                            OtherModsApi.call(part("getIngredientManager"), "getAllItemStacks");
            Set<String> ids = new TreeSet<>();
            stacks.forEach(stack -> ids.add(OtherModsThing.id((ItemStack) stack)));
            return ids;
        }

        @Override
        public Optional<String> listItemAtMouse() {
            var hovered =
                    (Optional<?>)
                            OtherModsApi.call(
                                    part("getIngredientListOverlay"), "getIngredientUnderMouse");
            return hovered.map(typed -> OtherModsApi.call(typed, "getIngredient"))
                    .filter(ItemStack.class::isInstance)
                    .map(stack -> OtherModsThing.id((ItemStack) stack));
        }

        @Override
        public boolean showsRecipes(Minecraft client) {
            return client.gui.screen() != null && OtherModsApi.isA(client.gui.screen(), RECIPES);
        }

        @Override
        public List<Recipe> recipes(Minecraft client) {
            Object layouts = OtherModsApi.call(client.gui.screen(), "getRecipeLayouts");
            List<Recipe> found = new ArrayList<>();
            for (Object row : (List<?>) OtherModsApi.read(layouts, "recipeLayoutsWithButtons")) {
                Object layout = OtherModsApi.call(row, "getRecipeLayout");
                Object recipe = OtherModsApi.call(layout, "getRecipe");
                String id =
                        recipe instanceof RecipeHolder<?> holder
                                ? holder.id().identifier().toString()
                                : recipe.getClass().getName();
                found.add(new Recipe(id, Input.grid(inputs(layout))));
            }
            return found;
        }

        private static List<Input> inputs(Object layout) {
            Object view = OtherModsApi.call(layout, "getRecipeSlotsView");
            List<Input> inputs = new ArrayList<>();
            for (Object slot : (List<?>) OtherModsApi.call(view, "getSlotViews")) {
                Set<String> items = new TreeSet<>();
                ((Stream<?>) OtherModsApi.call(slot, "getItemStacks"))
                        .forEach(stack -> items.add(OtherModsThing.id((ItemStack) stack)));
                boolean isInput = "INPUT".equals(OtherModsApi.call(slot, "getRole").toString());
                if (isInput && !items.isEmpty()) {
                    // The area with the background starts at one place for all slots: JEI keeps the
                    // background's own place relative to its slot.
                    Object area = OtherModsApi.read(slot, "rect");
                    int x = (int) OtherModsApi.call(area, "getX");
                    int y = (int) OtherModsApi.call(area, "getY");
                    inputs.add(new Input(x, y, items));
                }
            }
            return inputs;
        }
    }

    /** Roughly Enough Items 26. */
    record Rei() implements OtherModsViewer {
        private static final String RUNTIME = "me.shedaniel.rei.api.client.REIRuntime";
        private static final String ENTRIES =
                "me.shedaniel.rei.api.client.registry.entry.EntryRegistry";
        private static final String CONFIG = "me.shedaniel.rei.api.client.config.ConfigObject";
        private static final String SCREEN_TYPE =
                "me.shedaniel.rei.api.client.gui.config.DisplayScreenType";
        private static final String RECIPES =
                "me.shedaniel.rei.impl.client.gui.screen.DefaultDisplayViewingScreen";
        private static final String SLOT = "me.shedaniel.rei.api.client.gui.widgets.Slot";
        private static final byte INPUT = 1;

        @Override
        public String mod() {
            return "roughlyenoughitems";
        }

        private static Object runtime() {
            return OtherModsApi.callStatic(RUNTIME, "getInstance");
        }

        private static Optional<?> overlay() {
            return (Optional<?>) OtherModsApi.call(runtime(), "getOverlay");
        }

        @Override
        public boolean isReady() {
            return !knownItems().isEmpty();
        }

        @Override
        public void chooseDefaults() {
            Object config = OtherModsApi.callStatic(CONFIG, "getInstance");
            Object original = OtherModsApi.readStatic(SCREEN_TYPE, "ORIGINAL");
            OtherModsApi.call(config, "setRecipeScreenType", original);
        }

        @Override
        public void search(String text) {
            Object field = OtherModsApi.call(runtime(), "getSearchTextField");
            require(field != null, "REI shows no search field");
            OtherModsApi.call(field, "setText", text);
        }

        @Override
        public Set<String> knownItems() {
            Object registry = OtherModsApi.callStatic(ENTRIES, "getInstance");
            Set<String> ids = new TreeSet<>();
            ((Stream<?>) OtherModsApi.call(registry, "getEntryStacks"))
                    .forEach(entry -> item(entry).ifPresent(ids::add));
            return ids;
        }

        private static Optional<String> item(Object entry) {
            return OtherModsApi.call(entry, "getValue") instanceof ItemStack stack
                            && !stack.isEmpty()
                    ? Optional.of(OtherModsThing.id(stack))
                    : Optional.empty();
        }

        @Override
        public Optional<String> listItemAtMouse() {
            return overlay()
                    .map(overlay -> OtherModsApi.call(overlay, "getEntryList"))
                    .map(list -> OtherModsApi.call(list, "getFocusedStack"))
                    .flatMap(Rei::item);
        }

        @Override
        public boolean showsRecipes(Minecraft client) {
            return client.gui.screen() != null && OtherModsApi.isA(client.gui.screen(), RECIPES);
        }

        /** Returns the page as one recipe: its slots do not say to which display they belong. */
        @Override
        public List<Recipe> recipes(Minecraft client) {
            Object screen = client.gui.screen();
            List<String> ids = new ArrayList<>();
            for (Object display : (List<?>) OtherModsApi.call(screen, "getCurrentDisplayed")) {
                Object recipe = OtherModsApi.call(display, "provideInternalDisplay");
                var id = (Optional<?>) OtherModsApi.call(recipe, "getDisplayLocation");
                ids.add(id.map(Object::toString).orElse("no id"));
            }
            List<Input> inputs = new ArrayList<>();
            for (Object widget : (List<?>) OtherModsApi.call(screen, "widgets")) {
                addInputs(widget, inputs);
            }
            return List.of(new Recipe(String.join(" ", ids), Input.grid(inputs)));
        }

        private static void addInputs(Object widget, List<Input> inputs) {
            if (OtherModsApi.isA(widget, SLOT)) {
                Set<String> items = new TreeSet<>();
                for (Object entry : (List<?>) OtherModsApi.call(widget, "getEntries")) {
                    item(entry).ifPresent(items::add);
                }
                if ((byte) OtherModsApi.call(widget, "getNoticeMark") == INPUT
                        && !items.isEmpty()) {
                    Object bounds = OtherModsApi.call(widget, "getBounds");
                    int x = (int) OtherModsApi.read(bounds, "x");
                    int y = (int) OtherModsApi.read(bounds, "y");
                    inputs.add(new Input(x, y, items));
                }
            } else if (widget instanceof ContainerEventHandler parent) {
                parent.children().forEach(child -> addInputs(child, inputs));
            }
        }
    }
}
