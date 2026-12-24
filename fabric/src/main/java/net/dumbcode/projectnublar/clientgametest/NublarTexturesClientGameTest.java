package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * F1.8 X13. Does any block or item of the mod show the missing texture, the magenta and black
 * squares? The registries give the list, so a new block or item is checked too. Only the blocks and
 * items of the GameTests, named {@code gametest_...}, are left out.
 *
 * <p>Blocks: a player places each block with its item (a machine with its assembled item, the wires
 * with a spool on two posts), hits it in Survival, falls on it and breaks it in Creative. The code
 * reads the sprite of the chips. It also reads the particle sprite and the model faces of every
 * state of the block. Items: the code reads the faces of each stack of the mod's creative tabs, and
 * of each item in no tab, in a slot, in the hand and on the ground, and the sprite of its crumbs.
 *
 * <p>A fault goes to the log as {@code [X13] FINDING <block or item> <where>} and does not fail the
 * scene. The scene fails when a block or an item could not be checked. The last line is {@code
 * [X13] checked N blocks and M item stacks, K findings}.
 *
 * <p>The code does not read the texture files of block entity and entity renderers. The pictures
 * show them only in part.
 *
 * <ul>
 *   <li>{@code x13_breaks}: one tile per block, in the order of {@code x13_breaks.txt}, in the
 *       first tick of its break. Correct: a burst of chips in the colours of the block.
 *   <li>{@code x13_break_<block>}, {@code x13_hit_<block>}, {@code x13_land_<block>}: only for a
 *       finding. They show the fault: chips in magenta and black. A landing is seen from above.
 *   <li>{@code x13_items_<n>}: each page of each creative tab of the mod. Correct: every slot has
 *       an icon, none with magenta and black squares.
 *   <li>{@code x13_item_<item>}: only for a finding: the item in the hand, in the first hotbar slot
 *       and on the ground in front of the player.
 * </ul>
 */
public final class NublarTexturesClientGameTest implements FabricClientGameTest {
    private static final WindowSize BLOCK_WINDOW = new WindowSize(640, 480, 2);
    private static final int TAB_SLOTS = 45;
    private static final int TAB_ROWS = 5;
    private static final int CRUMB_DRAWS = 16;
    private static final int MAX_ITEM_PICTURES = 30;
    private static final Vec3 ITEM_FEET = new Vec3(4.5, -60, -8.5);
    private static final Vec3 ITEM_GROUND = new Vec3(4.5, -60, -6.5);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            var play = new IncubatorPlay(context, world);
            play.calmWorld();
            // The player falls on each block. The rule does not stop the chips of a landing.
            world.getServer()
                    .runOnServer(server ->
                            server.overworld()
                                    .getGameRules()
                                    .set(GameRules.FALL_DAMAGE, false, server));
            var parts = new SceneParts("X13");
            var findings = new TextureFindings();
            int blocks = checkBlocks(play, parts, findings);
            int stacks = new ItemCheck(play, parts, findings).run();
            Constants.LOG.info(
                    "[X13] checked {} blocks and {} item stacks, {} findings",
                    blocks,
                    stacks,
                    findings.count());
            parts.finish();
        }
    }

    private static int checkBlocks(IncubatorPlay play, SceneParts parts, TextureFindings findings) {
        List<Block> blocks =
                BuiltInRegistries.BLOCK.stream()
                        .filter(block ->
                                TextureFindings.isShipped(BuiltInRegistries.BLOCK.getKey(block)))
                        .toList();
        require(!blocks.isEmpty(), "The registry has no block of the mod");
        var probe = new BlockChipProbe(play, parts, findings);
        try (Restore _ = play.scene.window(BLOCK_WINDOW);
                Restore _ = play.scene.hideReadouts()) {
            blocks.forEach(probe::check);
            parts.run("sheet of breaks", probe::saveSheet);
        }
        play.input.gameMode(GameType.CREATIVE);
        return blocks.size();
    }

    /** The check of all stacks. GameTest thread only. */
    private static final class ItemCheck {
        private final IncubatorPlay play;
        private final SceneParts parts;
        private final TextureFindings findings;

        /** The items of the stacks that were checked. */
        private final Set<Item> checked = new HashSet<>();

        /** The first faulty stack of each item. */
        private final Map<Item, ItemStack> faulty = new LinkedHashMap<>();

        private int stackCount;
        private int sheetCount;

        private ItemCheck(IncubatorPlay play, SceneParts parts, TextureFindings findings) {
            this.play = play;
            this.parts = parts;
            this.findings = findings;
        }

        /** Checks the tabs and the items in no tab and returns the count of stacks. */
        private int run() {
            List<CreativeModeTab> tabs =
                    BuiltInRegistries.CREATIVE_MODE_TAB.stream()
                            .filter(tab ->
                                    TextureFindings.isShipped(
                                            BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab)))
                            .toList();
            require(!tabs.isEmpty(), "The registry has no creative tab of the mod");
            try (Restore _ = play.scene.window(ProcessorScene.LARGE_ICONS);
                    Restore _ = play.scene.hideReadouts()) {
                play.input.give(Map.of());
                for (CreativeModeTab tab : tabs) {
                    parts.run("tab " + tab.getDisplayName().getString(), () -> checkTab(tab));
                }
                play.closeAnyScreen();
                parts.run("items in no tab", this::checkOtherItems);
                parts.run("pictures of faulty items", this::photographFaulty);
            }
            return stackCount;
        }

        private void checkTab(CreativeModeTab tab) {
            play.context.runOnClient(client -> {
                var screen =
                        new CreativeModeInventoryScreen(
                                client.player,
                                client.player.connection.enabledFeatures(),
                                client.options.operatorItemsTab().get());
                client.gui.setScreen(screen);
                screen.setSelectedTab(tab);
                require(screen.getSelectedTab() == tab, "The tab was not selected");
            });
            play.input.parkMouse();
            play.context.waitTicks(2);
            List<ItemStack> stacks =
                    play.context.computeOnClient(
                            client -> List.copyOf(creative(client).getMenu().items));
            require(
                    !stacks.isEmpty() && stacks.size() == tab.getDisplayItems().size(),
                    "The screen has "
                            + stacks.size()
                            + " of "
                            + tab.getDisplayItems().size()
                            + " stacks");
            checkStacks(stacks);
            photographPages(tab, stacks);
        }

        /** Turns the mouse wheel from page to page until every stack was in a slot. */
        private void photographPages(CreativeModeTab tab, List<ItemStack> stacks) {
            Set<ItemStack> seen = Collections.newSetFromMap(new IdentityHashMap<>());
            while (seen.size() < stacks.size()) {
                int before = seen.size();
                seen.addAll(play.context.computeOnClient(ItemCheck::shownStacks));
                require(
                        seen.size() > before,
                        "The wheel shows no more than " + before + " of " + stacks.size());
                String name = "x13_items_" + ++sheetCount;
                play.scene.capture(name);
                Constants.LOG.info(
                        "[X13] {}: {}, {} of {} stacks so far",
                        name,
                        tab.getDisplayName().getString(),
                        seen.size(),
                        stacks.size());
                for (int row = 0; row < TAB_ROWS; row++) {
                    play.context.getInput().scroll(-1);
                }
                play.context.waitTick();
            }
        }

        private static CreativeModeInventoryScreen creative(Minecraft client) {
            require(
                    client.gui.screen() instanceof CreativeModeInventoryScreen,
                    "The creative inventory is closed");
            return (CreativeModeInventoryScreen) client.gui.screen();
        }

        private static List<ItemStack> shownStacks(Minecraft client) {
            List<ItemStack> shown = new ArrayList<>();
            for (int slot = 0; slot < TAB_SLOTS; slot++) {
                ItemStack stack = creative(client).getMenu().getSlot(slot).getItem();
                if (!stack.isEmpty()) {
                    shown.add(stack);
                }
            }
            return shown;
        }

        private void checkOtherItems() {
            List<ItemStack> others =
                    BuiltInRegistries.ITEM.stream()
                            .filter(item ->
                                    TextureFindings.isShipped(BuiltInRegistries.ITEM.getKey(item))
                                            && !checked.contains(item))
                            .map(ItemStack::new)
                            .toList();
            Constants.LOG.info("[X13] items in no tab: {}", others);
            checkStacks(others);
        }

        private void checkStacks(List<ItemStack> stacks) {
            for (ItemStack stack : stacks) {
                Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                List<String> faults = play.context.computeOnClient(client -> faults(client, stack));
                for (String fault : faults) {
                    findings.add(id, "\"" + stack.getHoverName().getString() + "\" " + fault);
                    faulty.putIfAbsent(stack.getItem(), stack.copy());
                }
                checked.add(stack.getItem());
                stackCount++;
            }
        }

        /** Returns what is wrong with a stack in each place that a player sees it in. */
        private static List<String> faults(Minecraft client, ItemStack stack) {
            List<String> faults = new ArrayList<>();
            for (Place place : Place.values()) {
                var look = new ItemStackRenderState();
                client.getItemModelResolver()
                        .updateForTopItem(
                                look, stack, place.display, client.level, client.player, 0);
                var drawn = new ItemQuads();
                look.submit(new PoseStack(), drawn, 0, 0, 0);
                if (drawn.quads.isEmpty()) {
                    faults.add(place.label + ": draws nothing");
                } else if (ItemQuads.sprites(drawn.quads).stream()
                        .anyMatch(TextureFindings::isMissing)) {
                    faults.add(place.label + ": missing texture");
                }
                // Vanilla takes the crumbs of an item that is eaten or breaks from this look.
                if (place == Place.DROPPED && hasMissingCrumb(look)) {
                    faults.add("crumbs: missing texture");
                }
            }
            return faults;
        }

        /** Vanilla picks one layer of the item at random for each crumb, so this draws often. */
        private static boolean hasMissingCrumb(ItemStackRenderState look) {
            RandomSource random = RandomSource.create(0L);
            for (int draw = 0; draw < CRUMB_DRAWS; draw++) {
                var material = look.pickParticleMaterial(random);
                if (material != null
                        && TextureFindings.isMissing(material.sprite().contents().name())) {
                    return true;
                }
            }
            return false;
        }

        /** Shows each faulty item in the hand, in the hotbar and on the ground. */
        private void photographFaulty() {
            if (faulty.size() > MAX_ITEM_PICTURES) {
                Constants.LOG.warn(
                        "[X13] pictures of only {} of {} faulty items",
                        MAX_ITEM_PICTURES,
                        faulty.size());
            }
            play.input.select(0);
            for (ItemStack stack : faulty.values().stream().limit(MAX_ITEM_PICTURES).toList()) {
                play.clearGround();
                play.input.give(Map.of(0, stack));
                play.world
                        .getServer()
                        .runOnServer(server -> {
                            var level = server.overworld();
                            var item =
                                    new ItemEntity(
                                            level,
                                            ITEM_GROUND.x,
                                            ITEM_GROUND.y,
                                            ITEM_GROUND.z,
                                            stack.copy());
                            item.setDeltaMovement(Vec3.ZERO);
                            item.setNeverPickUp();
                            level.addFreshEntity(item);
                        });
                play.input.stand(ITEM_FEET, ITEM_GROUND);
                // The hand is down for some ticks after a change of the held item.
                play.context.waitTicks(10);
                String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                play.scene.capture("x13_item_" + name);
            }
            play.clearGround();
        }
    }

    /** A place in which a player sees an item. */
    private enum Place {
        SLOT("slot", ItemDisplayContext.GUI),
        HAND("hand", ItemDisplayContext.FIRST_PERSON_RIGHT_HAND),
        DROPPED("dropped", ItemDisplayContext.GROUND);

        private final String label;
        private final ItemDisplayContext display;

        Place(String label, ItemDisplayContext display) {
            this.label = label;
            this.display = display;
        }
    }
}
