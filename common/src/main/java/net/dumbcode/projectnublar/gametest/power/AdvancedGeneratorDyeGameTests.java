package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.CORE;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.place;

import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.DyedItemGameTests;
import net.dumbcode.projectnublar.menutypes.AdvancedGeneratorMenu;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.LockCode;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Uses the player's held stack on the generator and checks the hand, menu and core together. */
public final class AdvancedGeneratorDyeGameTests {
    private static final int PUMP = 11;

    private AdvancedGeneratorDyeGameTests() {
        throw new AssertionError();
    }

    /** A survival player pays one dye for each new hull colour. */
    public static void advancedGeneratorTakesADyeAndUsesOne(GameTestHelper helper) {
        var machine = place(helper);
        helper.assertTrue(machine.core().dye().isNone(), "new generator already dyed");
        dye(machine, 0, DyeColor.RED, 1);
        dye(machine, 0, DyeColor.BLUE, 1);
        helper.succeed();
    }

    /** Repeating a colour keeps the stack and sends no further update. */
    public static void advancedGeneratorSameColourUsesNoDye(GameTestHelper helper) {
        var machine = place(helper);
        dye(machine, 0, DyeColor.RED, 1);
        int before = machine.core().blockUpdatesSent();
        dye(machine, 1, DyeColor.RED, 2);
        helper.assertValueEqual(machine.core().blockUpdatesSent(), before, "repeat dye updates");
        helper.succeed();
    }

    /** A player with creative abilities colours a part for free. */
    public static void advancedGeneratorCreativePlayerKeepsTheDye(GameTestHelper helper) {
        var machine = place(helper);
        GameType.CREATIVE.updatePlayerAbilities(machine.player().getAbilities());
        helper.assertTrue(machine.player().hasInfiniteMaterials(), "no creative materials");
        dye(machine, 1, DyeColor.LIME, 2);
        helper.succeed();
    }

    /** A player without build permission can neither replace nor remove a colour. */
    public static void advancedGeneratorAdventurePlayerChangesNothing(GameTestHelper helper) {
        var machine = place(helper);
        dye(machine, 0, DyeColor.BLUE, 1);
        GameType.ADVENTURE.updatePlayerAbilities(machine.player().getAbilities());
        helper.assertFalse(machine.player().mayBuild(), "adventure player can build");
        int before = machine.core().blockUpdatesSent();
        tool(machine, 1, Items.DYE.pick(DyeColor.RED), 2);
        assertColour(machine, DyeColor.BLUE);
        tool(machine, PUMP, Items.WET_SPONGE, 2);
        assertColour(machine, DyeColor.BLUE);
        helper.assertValueEqual(machine.core().blockUpdatesSent(), before, "refused updates");
        helper.succeed();
    }

    /** The lock on the core also protects its other cells. */
    public static void advancedGeneratorLockRefusesTheDye(GameTestHelper helper) {
        var machine = place(helper);
        var items = helper.getLevel().registryAccess().lookupOrThrow(Registries.ITEM);
        var lock = new LockCode(ItemPredicate.Builder.item().of(items, Items.DIAMOND).build());
        machine.core()
                .applyComponents(
                        DataComponentMap.builder().set(DataComponents.LOCK, lock).build(),
                        DataComponentPatch.EMPTY);
        helper.assertFalse(machine.core().canOpen(machine.player()), "unlocked core");
        int before = machine.core().blockUpdatesSent();
        tool(machine, 15, Items.DYE.pick(DyeColor.RED), 2);
        helper.assertTrue(machine.core().dye().isNone(), "locked core took dye");
        helper.assertValueEqual(machine.core().blockUpdatesSent(), before, "locked updates");
        helper.succeed();
    }

    /** Both tools leave the breaker off at a hit that an empty hand would use to start it. */
    public static void advancedGeneratorDyeOnThePumpDoesNotSwitchIt(GameTestHelper helper) {
        var machine = place(helper);
        dye(machine, PUMP, DyeColor.RED, 1);
        machine.assertState(State.OFF);
        tool(machine, PUMP, Items.WET_SPONGE, 2);
        helper.assertTrue(machine.core().dye().isNone(), "pump kept its colour");
        machine.assertState(State.OFF);
        machine.click(State.STARTING);
        helper.succeed();
    }

    /** Each of the sixteen cells receives a different vanilla dye on its outer face. */
    public static void advancedGeneratorDyeOnAnyCellColoursTheCore(GameTestHelper helper) {
        var machine = place(helper);
        DyeColor[] colours = DyeColor.values();
        for (int cell = 0; cell < 16; cell++) {
            dye(machine, cell, colours[cell], 1);
        }
        helper.succeed();
    }

    /** Ordinary items still open the menu on the same cell where the dye ended the use. */
    public static void advancedGeneratorDyeOpensNoMenu(GameTestHelper helper) {
        var machine = place(helper);
        dye(machine, 0, DyeColor.BLUE, 1);
        var player = machine.player();
        var result = use(player, machine.core().getBlockPos(), Direction.WEST, Items.STICK);
        helper.assertValueEqual(result, InteractionResult.CONSUME, "ordinary use");
        helper.assertTrue(
                player.containerMenu instanceof AdvancedGeneratorMenu, "no menu for stick");
        assertHand(helper, player, Items.STICK, 2);
        assertColour(machine, DyeColor.BLUE);
        helper.succeed();
    }

    /** A wet sponge clears paint once and stays wet even on the plain hull. */
    public static void advancedGeneratorWetSpongeClearsTheColourAndStaysWet(GameTestHelper helper) {
        var machine = place(helper);
        dye(machine, 0, DyeColor.RED, 1);
        tool(machine, 15, Items.WET_SPONGE, 2);
        helper.assertTrue(machine.core().dye().isNone(), "sponge left paint");
        int before = machine.core().blockUpdatesSent();
        tool(machine, 0, Items.WET_SPONGE, 2);
        helper.assertTrue(machine.core().dye().isNone(), "sponge added paint");
        helper.assertValueEqual(machine.core().blockUpdatesSent(), before, "plain hull updates");
        helper.succeed();
    }

    /** The nested dye key survives a reload alongside the breaker and disappears on a wash. */
    public static void advancedGeneratorKeepsItsColourAcrossAReload(GameTestHelper helper) {
        var machine = place(helper);
        machine.click(State.STARTING);
        dye(machine, 1, DyeColor.LIME, 1);
        CompoundTag saved = machine.save();
        helper.assertFalse(saved.contains("dye_color") || saved.contains("dye"), "root dye");
        helper.assertValueEqual(
                saved.getCompoundOrEmpty("projectnublar").getStringOr("dye_color", ""),
                "lime",
                "saved colour");
        var restored = machine.reload();
        restored.assertState(State.STARTING);
        assertColour(restored, DyeColor.LIME);
        tool(restored, 1, Items.WET_SPONGE, 2);
        helper.assertFalse(
                restored.save().getCompoundOrEmpty("projectnublar").contains("dye_color"),
                "saved paint after sponge");
        helper.assertTrue(restored.reload().core().dye().isNone(), "paint came back");
        helper.succeed();
    }

    /** Each change sends one update, and a missing colour clears the same receiving core. */
    public static void advancedGeneratorColourIsInTheUpdateTagAndClearsThere(
            GameTestHelper helper) {
        var machine = place(helper);
        int before = machine.core().blockUpdatesSent();
        dye(machine, 1, DyeColor.RED, 1);
        helper.assertValueEqual(machine.core().blockUpdatesSent(), before + 1, "dye updates");
        CompoundTag painted = machine.update();
        helper.assertValueEqual(
                painted.getCompoundOrEmpty("dye").getStringOr("body", ""), "red", "synced body");
        helper.assertFalse(painted.contains("projectnublar"), "sent save data");
        var receiver = machine.copy(painted);
        helper.assertTrue(receiver.dye().body() == DyeColor.RED, "receiver missed red");

        tool(machine, 0, Items.WET_SPONGE, 2);
        helper.assertValueEqual(machine.core().blockUpdatesSent(), before + 2, "wash updates");
        CompoundTag plain = machine.update();
        helper.assertFalse(plain.contains("dye"), "sent empty dye");
        GridMemoryFixtures.load(helper, receiver, plain);
        helper.assertTrue(receiver.dye().isNone(), "receiver kept stale paint");
        helper.succeed();
    }

    /** The same tools that paint and wash a finished generator must wait for assembly. */
    public static void dyeAndSpongeNameTheMissingGeneratorPart(GameTestHelper helper) {
        var finished = place(helper);
        dye(finished, 15, DyeColor.RED, 1);
        tool(finished, 15, Items.WET_SPONGE, 2);
        helper.assertTrue(finished.core().dye().isNone(), "sponge left paint");
        helper.getLevel().removeBlock(finished.core().getBlockPos(), false);

        var chassis = new ItemStack(ItemInit.ADVANCED_GENERATOR_CHASSIS.get());
        chassis.set(DataComponentInit.BODY_DYE.get(), DyeColor.LIME);
        var machine = placeItem(helper, finished.player(), chassis);
        assertColour(machine, DyeColor.LIME);
        machine.assertPartFirst(
                ItemInit.ADVANCED_GENERATOR_HOUSING.get(),
                () -> tool(machine, 15, Items.DYE.pick(DyeColor.RED), 2));
        assertColour(machine, DyeColor.LIME);
        machine.addPart(machine.core().getBlockPos(), ItemInit.ADVANCED_GENERATOR_HOUSING.get());
        machine.assertHint(
                AdvancedGeneratorFixtures.parts(31).subList(2, 5),
                () -> tool(machine, 15, Items.WET_SPONGE, 2));
        assertColour(machine, DyeColor.LIME);
        helper.succeed();
    }

    /** A Chassis carries both components even before the player fits the Housing. */
    public static void theChassisCarriesTheDyeAndTheName(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, CORE);
        player.setYRot(Direction.NORTH.toYRot());
        var name = Component.literal("South Fence");
        var named = new ItemStack(ItemInit.ADVANCED_GENERATOR_CHASSIS.get());
        named.set(DataComponents.CUSTOM_NAME, name);
        named.set(DataComponentInit.BODY_DYE.get(), DyeColor.LIME);
        var expected = named.copy();
        var machine = placeItem(helper, player, named);
        assertColour(machine, DyeColor.LIME);
        helper.assertTrue(name.equals(machine.core().getCustomName()), "name before mining");
        var last =
                AdvancedGeneratorCells.cellPos(machine.core().getBlockPos(), Direction.NORTH, 15);
        helper.assertTrue(player.gameMode.destroyBlock(last), "break unfinished generator");
        helper.assertTrue(
                ItemStack.matches(takeChassis(helper, DyeColor.LIME), expected),
                "Chassis lost its name or paint");
        helper.assertTrue(helper.getEntities(EntityTypes.ITEM).isEmpty(), "extra part");
        helper.succeed();
    }

    /** Each of the sixteen cells gives the five parts for the next placement. */
    public static void aGeneratorBuiltAgainFromItsOwnPartsHasItsDyeAndItsName(
            GameTestHelper helper) {
        var player = makeMenuPlayer(helper, CORE);
        player.setYRot(Direction.NORTH.toYRot());
        var name = Component.literal("South Fence");
        var chassis = new ItemStack(ItemInit.ADVANCED_GENERATOR_CHASSIS.get());
        chassis.set(DataComponents.CUSTOM_NAME, name);
        var machine = placeItem(helper, player, chassis);
        var otherParts = AdvancedGeneratorFixtures.parts(31).subList(1, 5);
        for (Item part : otherParts) {
            DyedItemGameTests.useItem(helper, player, CORE, new ItemStack(part));
        }
        dye(machine, PUMP, DyeColor.BLUE, 1);
        for (int cell = 0; cell < 16; cell++) {
            var target =
                    AdvancedGeneratorCells.cellPos(
                            machine.core().getBlockPos(), Direction.NORTH, cell);
            helper.assertTrue(player.gameMode.destroyBlock(target), "break at cell " + cell);
            var drop = takeChassis(helper, DyeColor.BLUE);
            helper.assertTrue(
                    name.equals(drop.get(DataComponents.CUSTOM_NAME)), "name at cell " + cell);
            machine = placeItem(helper, player, drop);
            for (Item part : otherParts) {
                var stack = DyedItemGameTests.takeDrop(helper, part);
                var blue = new ItemStack(part);
                blue.set(DataComponentInit.BODY_DYE.get(), DyeColor.BLUE);
                helper.assertTrue(ItemStack.matches(stack, blue), "wrong data on " + stack);
                DyedItemGameTests.useItem(helper, player, CORE, stack);
            }
            helper.assertTrue(helper.getEntities(EntityTypes.ITEM).isEmpty(), "extra loot");
            helper.assertValueEqual(
                    machine.core().getBlockState().getValue(AdvancedGeneratorBlock.PARTS),
                    31,
                    "rebuilt parts");
            assertColour(machine, DyeColor.BLUE);
            helper.assertTrue(
                    name.equals(machine.core().getCustomName()), "name after cell " + cell);
        }
        helper.succeed();
    }

    /** Block drop decay must leave one painted item when a blast breaks a part cell. */
    public static void aDyedAdvancedGeneratorInAnExplosionStillDropsExactlyOneItemWithItsDye(
            GameTestHelper helper) {
        var machine = place(helper);
        dye(machine, PUMP, DyeColor.RED, 1);
        var level = helper.getLevel();
        var rules = level.getGameRules();
        boolean previous = rules.get(GameRules.BLOCK_EXPLOSION_DROP_DECAY);
        try {
            rules.set(GameRules.BLOCK_EXPLOSION_DROP_DECAY, true, level.getServer());
            DyedItemGameTests.explodeCell(
                    helper, AdvancedGeneratorCells.cellPos(CORE, Direction.NORTH, PUMP));
            var drop = takeChassis(helper, DyeColor.RED);
            assertColour(placeItem(helper, machine.player(), drop), DyeColor.RED);
        } finally {
            rules.set(GameRules.BLOCK_EXPLOSION_DROP_DECAY, previous, level.getServer());
        }
        helper.succeed();
    }

    private static AdvancedGeneratorFixtures placeItem(
            GameTestHelper helper, ServerPlayer player, ItemStack stack) {
        DyedItemGameTests.useItem(helper, player, CORE.below(), stack);
        return new AdvancedGeneratorFixtures(
                helper, player, helper.getBlockEntity(CORE, AdvancedGeneratorBlockEntity.class));
    }

    private static ItemStack takeChassis(GameTestHelper helper, DyeColor colour) {
        helper.assertBlockPresent(Blocks.AIR, CORE);
        var drop = DyedItemGameTests.takeDrop(helper, ItemInit.ADVANCED_GENERATOR_CHASSIS.get());
        helper.assertTrue(drop.get(DataComponentInit.BODY_DYE.get()) == colour, "generator paint");
        return drop;
    }

    /** A Creative Generator keeps its ordinary menu use and takes no dye. */
    public static void advancedGeneratorDyeLeavesTheCreativeGeneratorAlone(GameTestHelper helper) {
        helper.setBlock(CORE, BlockInit.CREATIVE_GENERATOR.get());
        var generator = helper.getBlockEntity(CORE, GeneratorBlockEntity.class);
        var player = makeMenuPlayer(helper, CORE);
        Item dye = Items.DYE.pick(DyeColor.RED);
        var result = use(player, generator.getBlockPos(), Direction.WEST, dye);
        helper.assertValueEqual(result, InteractionResult.CONSUME, "Creative Generator use");
        helper.assertTrue(player.containerMenu instanceof GeneratorMenu, "no generator menu");
        helper.assertTrue(generator.dye().isNone(), "Creative Generator took dye");
        assertHand(helper, player, dye, 2);
        helper.succeed();
    }

    private static void dye(
            AdvancedGeneratorFixtures machine, int cell, DyeColor colour, int remaining) {
        tool(machine, cell, Items.DYE.pick(colour), remaining);
        assertColour(machine, colour);
    }

    private static void assertColour(AdvancedGeneratorFixtures machine, DyeColor colour) {
        var dye = machine.core().dye();
        machine.helper().assertTrue(dye.body() == colour, "expected " + colour + ", got " + dye);
        machine.helper().assertTrue(dye.glass() == null, "dyed glass");
    }

    private static void tool(
            AdvancedGeneratorFixtures machine, int cell, Item item, int remaining) {
        var pos =
                AdvancedGeneratorCells.cellPos(machine.core().getBlockPos(), Direction.NORTH, cell);
        Direction face = cell % 2 == 0 ? Direction.WEST : Direction.EAST;
        var player = machine.player();
        var result = use(player, pos, face, item);
        var helper = machine.helper();
        helper.assertValueEqual(result, InteractionResult.SUCCESS, "use on cell " + cell);
        helper.assertTrue(player.containerMenu == player.inventoryMenu, "menu on cell " + cell);
        assertHand(helper, player, item, remaining);
    }

    private static InteractionResult use(
            ServerPlayer player, BlockPos pos, Direction face, Item item) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 2));
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false);
        return player.gameMode.useItemOn(
                player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
    }

    private static void assertHand(
            GameTestHelper helper, ServerPlayer player, Item item, int count) {
        ItemStack held = player.getMainHandItem();
        helper.assertTrue(held.getItem() == item, "unexpected stack " + held);
        helper.assertValueEqual(held.getCount(), count, "items left in hand");
    }
}
