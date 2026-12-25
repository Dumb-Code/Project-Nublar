package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.breakAs;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.use;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Moves machines with the actual stacks from a survival break or a blast. */
public final class DyedItemGameTests {
    private static final BlockPos MASTER = new BlockPos(6, 1, 6);
    private static final BlockPos MOVED = new BlockPos(12, 1, 6);
    private static final float BLAST_POWER = 3.0F;
    private static final MachineDye RED = new MachineDye(DyeColor.RED, null);
    private static final MachineDye BLUE_GLASS = new MachineDye(null, DyeColor.BLUE);
    private static final MachineDye BOTH = new MachineDye(DyeColor.RED, DyeColor.BLUE);

    private DyedItemGameTests() {
        throw new AssertionError("No instances");
    }

    /** All four bases give the new master its colour before the second part goes on. */
    public static void aRedBodyComesBackAfterABreakAndARebuild(GameTestHelper helper) {
        for (var machine : machines()) {
            var parts = mine(helper, machine, RED);
            rebuild(helper, parts, RED);
        }
        helper.succeed();
    }

    /** The Egg Printer Body and the Incubator Lid restore blue glass on a plain base. */
    public static void aBlueGlassComesBackWithItsGlassPart(GameTestHelper helper) {
        for (var machine : List.of(BlockInit.EGG_PRINTER, BlockInit.INCUBATOR)) {
            rebuild(helper, mine(helper, machine, BLUE_GLASS), BLUE_GLASS);
        }
        helper.succeed();
    }

    /** Exchanges the two glass parts and checks both machines, including the clear glass. */
    public static void aBaseWithARedBodyAndALidFromABlueGlassMachineGiveRedAndBlue(
            GameTestHelper helper) {
        for (var machine : List.of(BlockInit.EGG_PRINTER, BlockInit.INCUBATOR)) {
            var red = new ArrayList<>(mine(helper, machine, RED));
            var blue = new ArrayList<>(mine(helper, machine, BLUE_GLASS));
            int glass = glassIndex(machine);
            ItemStack clear = red.set(glass, blue.get(glass));
            blue.set(glass, clear);
            rebuild(helper, red, BOTH);
            rebuild(helper, blue, MachineDye.NONE);
        }
        helper.succeed();
    }

    /** Plain parts also result from a loot query that omits the dyed master. */
    public static void aPlainMachineGivesABaseWithNoComponent(GameTestHelper helper) {
        for (var machine : machines()) {
            var plain = mine(helper, machine, MachineDye.NONE);
            var colours = glassIndex(machine) < 0 ? RED : BOTH;
            var owner = place(helper, machine, colours);
            var preview =
                    Block.getDrops(
                            owner.getBlockState(), helper.getLevel(), owner.getBlockPos(), null);
            helper.assertValueEqual(preview.size(), plain.size(), "parts without a master");
            for (int i = 0; i < plain.size(); i++) {
                helper.assertTrue(
                        ItemStack.matches(preview.get(i), plain.get(i)), "plain part " + i);
            }
            breakAs(helper, GameType.SURVIVAL, MASTER);
            takeParts(helper, machine, colours);
        }
        helper.succeed();
    }

    /** The same inventory slot accepts another plain base and refuses the painted base. */
    public static void aDyedBaseDoesNotStackWithAPlainOne(GameTestHelper helper) {
        var machine = BlockInit.SEQUENCER;
        ItemStack plain = mine(helper, machine, MachineDye.NONE).getFirst();
        ItemStack red = mine(helper, machine, RED).getFirst();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, plain);
        var inventory = player.getInventory();
        helper.assertTrue(inventory.getSlotWithRemainingSpace(plain.copy()) >= 0, "plain bases");
        helper.assertValueEqual(inventory.getSlotWithRemainingSpace(red), -1, "red base slot");
        helper.succeed();
    }

    /** Only the part with a blue window stops stacking with the matching plain part. */
    public static void aGlassPartWithOnlyAGlassColourHasGlassDyeAndTheBaseHasNone(
            GameTestHelper helper) {
        for (var machine : List.of(BlockInit.EGG_PRINTER, BlockInit.INCUBATOR)) {
            var plain = mine(helper, machine, MachineDye.NONE);
            var blue = mine(helper, machine, BLUE_GLASS);
            for (int i = 0; i < plain.size(); i++) {
                helper.assertValueEqual(
                        ItemStack.isSameItemSameComponents(plain.get(i), blue.get(i)),
                        i != glassIndex(machine),
                        "stacks with plain " + plain.get(i));
            }
        }
        helper.succeed();
    }

    /** The removed owner and the standing owner both supply the colours to a part cell. */
    public static void aBreakAtAPartCellAndAnExplosionKeepTheColours(GameTestHelper helper) {
        for (var machine : List.of(BlockInit.EGG_PRINTER, BlockInit.INCUBATOR)) {
            place(helper, machine, BOTH);
            breakAs(helper, GameType.SURVIVAL, MASTER.west());
            rebuild(helper, takeParts(helper, machine, BOTH), BOTH);

            place(helper, machine, BOTH);
            explodeCell(helper, MASTER.west());
            rebuild(helper, takeParts(helper, machine, BOTH), BOTH);
        }
        helper.succeed();
    }

    /** A pick on either cell gives a plain assembled item even when the base will drop red. */
    public static void aCreativeMachineItemAndPickBlockArePlain(GameTestHelper helper) {
        for (var machine : machines()) {
            var colours = glassIndex(machine) < 0 ? RED : BOTH;
            place(helper, machine, colours);
            var assembled = new ItemStack(machine.assembledItem().get());
            assertPlain(helper, assembled);
            assertPlain(helper, new ItemStack(machine.maxUpgradedItem().get()));
            for (var cell : List.of(MASTER, MASTER.west())) {
                var picked =
                        helper.getBlockState(cell)
                                .getCloneItemStack(
                                        helper.getLevel(), helper.absolutePos(cell), false);
                helper.assertTrue(ItemStack.matches(picked, assembled), "pick at " + cell);
            }
            breakAs(helper, GameType.SURVIVAL, MASTER);
            takeParts(helper, machine, colours);
        }
        helper.succeed();
    }

    /** The parts carry paint and the three diamonds drop separately, with none in the rebuild. */
    public static void theContentsStillDropOnce(GameTestHelper helper) {
        var machine = BlockInit.INCUBATOR;
        var owner = place(helper, machine, BOTH);
        owner.setItem(0, new ItemStack(Items.DIAMOND, 3));
        helper.assertValueEqual(owner.getItem(0).getCount(), 3, "diamonds before the break");
        breakAs(helper, GameType.SURVIVAL, MASTER.west());
        helper.assertItemEntityCountIs(Items.DIAMOND, MASTER, 3.0, 3);
        var parts = takeParts(helper, machine, BOTH);
        rebuild(helper, parts, BOTH);
        helper.assertItemEntityCountIs(Items.DIAMOND, MASTER, 3.0, 3);
        helper.succeed();
    }

    private static List<MachineRegistration<?>> machines() {
        return List.of(
                BlockInit.PROCESSOR_MACHINE,
                BlockInit.SEQUENCER,
                BlockInit.EGG_PRINTER,
                BlockInit.INCUBATOR);
    }

    // The expected carriers are independent of the definition under test.
    private static int glassIndex(MachineRegistration<?> machine) {
        if (machine == BlockInit.EGG_PRINTER) {
            return EggPrinterMachine.BODY;
        }
        return machine == BlockInit.INCUBATOR ? IncubatorMachine.LID : -1;
    }

    private static MachineBlockEntity place(
            GameTestHelper helper, MachineRegistration<?> machine, MachineDye colours) {
        var creative = helper.makeMockPlayer(GameType.CREATIVE);
        creative.setYRot(0);
        creative.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(machine.assembledItem().get()));
        helper.assertTrue(
                use(helper, creative, MASTER.below(), Direction.UP).consumesAction(), "place");
        var owner = helper.getBlockEntity(MASTER, MachineBlockEntity.class);
        var player = makeMenuPlayer(helper, MASTER);
        if (colours.body() != null) {
            SequencerDyeGameTests.dye(helper, player, MASTER, colours.body(), 1);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "body dye left");
        }
        if (colours.glass() != null) {
            BlockHitResult hit =
                    owner instanceof EggPrinterBlockEntity printer
                            ? EggPrinterFixtures.ray(helper, printer, player, 0.25, 0.75)
                            : IncubatorFixtures.ray(
                                    helper,
                                    (IncubatorBlockEntity) owner,
                                    player,
                                    new Vec3(-0.5, 1.4, -0.125),
                                    Direction.NORTH);
            EggPrinterFixtures.tool(helper, player, hit, Items.DYE.pick(colours.glass()), 2, 1);
        }
        helper.assertValueEqual(
                owner.dye(), colours, "before breaking " + machine.definition().name());
        return owner;
    }

    private static List<ItemStack> mine(
            GameTestHelper helper, MachineRegistration<?> machine, MachineDye colours) {
        place(helper, machine, colours);
        breakAs(helper, GameType.SURVIVAL, MASTER);
        return takeParts(helper, machine, colours);
    }

    private static List<ItemStack> takeParts(
            GameTestHelper helper, MachineRegistration<?> machine, MachineDye colours) {
        helper.assertBlockPresent(Blocks.AIR, MASTER);
        var parts = new ArrayList<ItemStack>();
        for (int i = 0; i < machine.partItems().size(); i++) {
            Item item = machine.partItems().get(i).get();
            ItemStack part = takeDrop(helper, item);
            var expected = new ItemStack(item);
            if (i == 0 && colours.body() != null) {
                expected.set(DataComponentInit.BODY_DYE.get(), colours.body());
            } else if (i == glassIndex(machine) && colours.glass() != null) {
                expected.set(DataComponentInit.GLASS_DYE.get(), colours.glass());
            } else {
                assertPlain(helper, part);
            }
            helper.assertTrue(ItemStack.matches(part, expected), "wrong components on " + part);
            helper.assertFalse(part.has(DataComponents.CONTAINER), "contents on " + part);
            parts.add(part);
        }
        return List.copyOf(parts);
    }

    private static void assertPlain(GameTestHelper helper, ItemStack stack) {
        helper.assertFalse(stack.has(DataComponentInit.BODY_DYE.get()), "body dye on " + stack);
        helper.assertFalse(stack.has(DataComponentInit.GLASS_DYE.get()), "glass dye on " + stack);
    }

    /** Takes exactly one dropped item from the arena, keeping its components for the next use. */
    public static ItemStack takeDrop(GameTestHelper helper, Item item) {
        var drops =
                helper.getEntities(EntityTypes.ITEM).stream()
                        .filter(drop -> drop.getItem().getItem() == item)
                        .toList();
        helper.assertValueEqual(drops.size(), 1, "drops of " + item);
        var drop = drops.getFirst();
        ItemStack stack = drop.getItem().copy();
        helper.assertValueEqual(stack.getCount(), 1, "count of " + item);
        drop.discard();
        return stack;
    }

    /** Blasts the centre of a cell with enough power to break it even on the weakest ray. */
    public static void explodeCell(GameTestHelper helper, BlockPos cell) {
        Vec3 centre = Vec3.atCenterOf(helper.absolutePos(cell));
        var level = helper.getLevel();
        level.explode(
                null, null, null, centre, BLAST_POWER, false, Level.ExplosionInteraction.BLOCK);
    }

    /** Uses one dropped item on a top face and checks the survival player's hand. */
    public static void useItem(
            GameTestHelper helper, Player player, BlockPos clicked, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var result = use(helper, player, clicked, Direction.UP);
        helper.assertTrue(result.consumesAction(), "item use at " + clicked);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "item left after use at " + clicked);
    }

    private static void rebuild(GameTestHelper helper, List<ItemStack> parts, MachineDye expected) {
        var player = makeMenuPlayer(helper, MOVED);
        useItem(helper, player, MOVED.below(), parts.getFirst());
        var owner = helper.getBlockEntity(MOVED, MachineBlockEntity.class);
        helper.assertValueEqual(owner.dye(), new MachineDye(expected.body(), null), "base alone");
        for (int i = 1; i < parts.size(); i++) {
            useItem(helper, player, MOVED, parts.get(i));
        }
        helper.assertTrue(owner.isAssembled(), "unfinished rebuild");
        helper.assertValueEqual(owner.dye(), expected, "rebuilt " + owner.definition().name());
        helper.assertTrue(owner.isEmpty(), "inventory came back with the parts");
        helper.getLevel().removeBlock(owner.getBlockPos(), false);
    }
}
