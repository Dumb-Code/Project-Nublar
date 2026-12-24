package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.IncubatorPlay.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The ways in which a full machine breaks, and the piston that cannot move it. */
final class IncubatorBreaks {
    private static final int COUNT_AGAIN_TICKS = 10;
    private static final int BLAST_TICKS = 160;
    private static final int CLOSE_TICKS = 40;
    private static final int PISTON_TICKS = 10;
    private static final int CURSOR_SLOT = 20;
    private static final int CURSOR_COUNT = 5;
    private static final AABB DROPS = new AABB(-2.5, -0.5, -2, 2.5, 1.5, 3).move(MASTER);

    /** A piston with nothing in front of it, out of the picture: it shows that the power works. */
    private static final BlockPos FREE_PISTON = MASTER.offset(-10, 0, -2);

    private static final Vec3 DOWN_VIEW = new Vec3(-0.2, 1, -1);

    private final IncubatorYard yard;
    private final IncubatorPlay play;

    IncubatorBreaks(IncubatorYard yard) {
        this.yard = yard;
        this.play = yard.play;
    }

    /** B5. The left mouse button of a survival player. */
    void byHand() {
        yard.fill();
        play.closeAnyScreen();
        List<ItemStack> expected;
        // No percent may change between the reading and the break.
        try (Restore _ = play.scene.frozenTicks()) {
            play.context.waitTicks(2);
            expected = play.world.getServer().computeOnServer(IncubatorBreaks::contents);
            requireNineShares(expected);
            play.input.aim(
                    IncubatorPlay.standBefore(MASTER),
                    PlayerInput.faceCentre(MASTER.west(), Direction.NORTH),
                    hit -> IncubatorPlay.isCell(hit.getBlockPos()));
            play.context.getInput().pressMouse(GLFW_MOUSE_BUTTON_LEFT);
            play.input.sync();
            requireGone();
            requireDrops("B5 at once", expected, false);
        }
        play.context.waitTicks(COUNT_AGAIN_TICKS);
        requireDrops("B5 after 10 ticks", expected, false);
        play.worldPicture("f18_b5_drops", DROPS, DOWN_VIEW);
    }

    /** X9. An explosion behind the machine while a player has the screen open. */
    void byExplosion(String name, String entity, String data) {
        yard.fill();
        play.input.command("difficulty easy");
        play.input.command("effect give @p minecraft:resistance 60 255 true");
        // What the player holds on the cursor must come back to the player.
        play.input.put(Map.of(CURSOR_SLOT, new ItemStack(Items.COBBLESTONE, CURSOR_COUNT)));
        play.input.clickSlot(play.input.inventorySlot(CURSOR_SLOT), GLFW_MOUSE_BUTTON_LEFT);
        Vec3 behind = Vec3.atBottomCenterOf(MASTER.south(2)).add(-0.5, 0, 0);
        play.input.command(
                "summon " + entity + " " + behind.x + " " + behind.y + " " + behind.z + " " + data);
        List<ItemStack> expected = lastContents();
        requireNineShares(expected);
        requireDrops("X9 " + name + " at once", expected, true);
        play.context.waitFor(client -> client.gui.screen() == null, CLOSE_TICKS);
        play.input.sync();
        requireGone();
        play.context.waitTicks(COUNT_AGAIN_TICKS);
        requireDrops("X9 " + name + " after 10 ticks", expected, true);
        int held = play.input.count(stack -> stack.is(Items.COBBLESTONE));
        require(held == CURSOR_COUNT, "The cursor's stack came back as " + held);
        requireGone();
        play.worldPicture("f18_x9_" + name + "_after", DROPS, DOWN_VIEW);
    }

    /** X9. The machine blocks a piston, so nothing changes and the screen stays open. */
    void byPiston() {
        yard.fill();
        List<ItemStack> before = play.world.getServer().computeOnServer(IncubatorBreaks::contents);
        List<String> bed =
                play.world
                        .getServer()
                        .computeOnServer(
                                server -> IncubatorPlay.bed(IncubatorPlay.machine(server)));
        BlockPos piston = MASTER.west(2);
        play.world
                .getServer()
                .runOnServer(server -> {
                    placePoweredPiston(server.overworld(), piston);
                    placePoweredPiston(server.overworld(), FREE_PISTON);
                });
        play.context.waitTicks(PISTON_TICKS);
        play.world
                .getServer()
                .runOnServer(server -> {
                    var free = server.overworld().getBlockState(FREE_PISTON);
                    require(
                            free.is(Blocks.PISTON) && free.getValue(PistonBaseBlock.EXTENDED),
                            "The piston with free space did not extend: " + free);
                    require(
                            server.overworld().hasNeighborSignal(piston),
                            "The piston at the Incubator has no power");
                    var state = server.overworld().getBlockState(piston);
                    require(
                            state.is(Blocks.PISTON) && !state.getValue(PistonBaseBlock.EXTENDED),
                            "The piston pushed the Incubator: " + state);
                    require(
                            IncubatorPlay.ground(server.overworld()).isEmpty()
                                    && kinds(contents(server)).equals(kinds(before))
                                    && IncubatorPlay.bed(IncubatorPlay.machine(server)).equals(bed),
                            "The piston changed the Incubator: "
                                    + words(before)
                                    + " to "
                                    + words(contents(server)));
                });
        require(play.isOpen(), "The push closed the screen of a machine that still stands");
        play.scene.capture("f18_x9_piston_screen");
        play.closeAnyScreen();
        play.worldPicture(
                "f18_x9_piston_after",
                IncubatorBuildAndTurnClientGameTest.CLOSED.expandTowards(-1, 0, 0),
                EggPrinterScene.SHEET);
    }

    /** Places a piston that faces east with a block of redstone behind it. */
    private static void placePoweredPiston(ServerLevel level, BlockPos piston) {
        level.setBlockAndUpdate(
                piston,
                Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(piston.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
    }

    /** Follows the machine up to the explosion and returns what it held in the last tick. */
    private List<ItemStack> lastContents() {
        List<ItemStack> last = List.of();
        for (int tick = 0; tick < BLAST_TICKS; tick++) {
            boolean stands =
                    play.world
                            .getServer()
                            .computeOnServer(
                                    server -> IncubatorPlay.anyCellStands(server.overworld()));
            if (!stands) {
                return last;
            }
            last = play.world.getServer().computeOnServer(IncubatorBreaks::contents);
            play.context.waitTick();
        }
        throw new IllegalStateException(
                "The Incubator still stands " + BLAST_TICKS + " ticks after the summon");
    }

    /** Returns copies of all that the break must drop: every slot and the five parts. */
    private static List<ItemStack> contents(MinecraftServer server) {
        var machine = IncubatorPlay.machine(server);
        List<ItemStack> all = new ArrayList<>();
        for (int slot = 0; slot < machine.getContainerSize(); slot++) {
            all.add(machine.getItem(slot).copy());
        }
        for (var part : BlockInit.INCUBATOR.partItems()) {
            all.add(new ItemStack(part.get()));
        }
        return merged(all);
    }

    /** Joins equal stacks: a drop splits a stack and lies in any order. */
    private static List<ItemStack> merged(List<ItemStack> stacks) {
        List<ItemStack> found = new ArrayList<>();
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack same =
                    found.stream()
                            .filter(other -> ItemStack.isSameItemSameComponents(other, stack))
                            .findFirst()
                            .orElse(null);
            if (same == null) {
                found.add(stack.copy());
            } else {
                same.grow(stack.getCount());
            }
        }
        return found;
    }

    private static void requireNineShares(List<ItemStack> contents) {
        List<ItemStack> eggs =
                contents.stream()
                        .filter(stack -> stack.is(ItemInit.UNINCUBATED_EGG.get()))
                        .toList();
        require(
                eggs.size() == EGG_PLACES
                        && eggs.stream()
                                        .map(egg -> DinoData.fromStack(egg).getIncubationProgress())
                                        .distinct()
                                        .count()
                                == EGG_PLACES,
                "The machine did not hold nine eggs with nine percents: " + words(eggs));
    }

    /**
     * Compares what lies there with what the machine held. Blocks of the floor do not count.
     *
     * @param withInventory also counts what the player picked up in a blast's ticks
     */
    private void requireDrops(String when, List<ItemStack> expected, boolean withInventory) {
        List<ItemStack> found =
                play.world
                        .getServer()
                        .computeOnServer(server -> {
                            List<ItemStack> all = new ArrayList<>();
                            for (ItemEntity item : IncubatorPlay.ground(server.overworld())) {
                                all.add(item.getItem());
                            }
                            if (withInventory) {
                                Inventory inventory = play.input.player().getInventory();
                                for (int i = 0; i < inventory.getContainerSize(); i++) {
                                    all.add(inventory.getItem(i));
                                }
                            }
                            all.removeIf(stack ->
                                    expected.stream()
                                            .noneMatch(want -> ItemStack.isSameItem(want, stack)));
                            return merged(all);
                        });
        Constants.LOG.info("[F18] {}: {}", when, words(found));
        List<String> wrong = difference(expected, found);
        require(wrong.isEmpty(), when + ", held and dropped differ: " + wrong);
    }

    private static List<String> difference(List<ItemStack> expected, List<ItemStack> found) {
        List<String> wrong = new ArrayList<>();
        for (ItemStack want : expected) {
            int count = count(found, want);
            if (count != want.getCount()) {
                wrong.add(count + " in place of " + words(List.of(want)));
            }
        }
        for (ItemStack extra : found) {
            if (count(expected, extra) == 0) {
                wrong.add("not held: " + words(List.of(extra)));
            }
        }
        return wrong;
    }

    /** Returns the count of each item. The percents of the eggs rise while the machine works. */
    private static Map<Item, Integer> kinds(List<ItemStack> stacks) {
        Map<Item, Integer> counts = new HashMap<>();
        stacks.forEach(stack -> counts.merge(stack.getItem(), stack.getCount(), Integer::sum));
        return counts;
    }

    private static int count(List<ItemStack> stacks, ItemStack wanted) {
        return stacks.stream()
                .filter(stack -> ItemStack.isSameItemSameComponents(stack, wanted))
                .mapToInt(ItemStack::getCount)
                .sum();
    }

    /** Returns the stacks with the species and the percent of each egg. */
    private static List<String> words(List<ItemStack> stacks) {
        return stacks.stream()
                .map(stack -> {
                    if (!stack.is(ItemInit.UNINCUBATED_EGG.get())) {
                        return stack.toString();
                    }
                    DinoData genome = DinoData.fromStack(stack);
                    return stack
                            + " of "
                            + genome.getBaseDino()
                            + " at "
                            + genome.getIncubationProgress();
                })
                .toList();
    }

    /** Requires that neither side has a cell or a block entity of the machine left. */
    private void requireGone() {
        play.world
                .getServer()
                .runOnServer(server ->
                        require(
                                !IncubatorPlay.anyCellStands(server.overworld()),
                                "The server still has a cell of the Incubator"));
        play.context.waitFor(client -> !IncubatorPlay.anyCellStands(client.level));
        play.context.runOnClient(client -> {
            for (int cell = 0; cell < 4; cell++) {
                BlockPos pos = IncubatorFixtures.cell(MASTER, cell);
                require(
                        client.level.getBlockEntity(pos) == null,
                        "A ghost of the Incubator stays at " + pos);
            }
        });
    }
}
