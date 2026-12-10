package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Survival right-clicks with an empty syringe, including mobs with their own interaction. */
public final class SyringeGameTests {
    private static final BlockPos DRAW_POS = new BlockPos(3, 2, 3);
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;
    private static final int COW_HP = 10;

    private SyringeGameTests() {
        throw new AssertionError();
    }

    /** One draw consumes one empty syringe, identifies its source and costs one hit point. */
    public static void aCowDrawGivesOneSyringeOfCowDna(GameTestHelper helper) {
        var cow = helper.spawn(EntityTypes.COW, DRAW_POS);
        Player player = player(helper, 2);
        draw(player, cow);
        assertEmptySyringes(helper, player, 1);
        DNAData sample = onlySample(helper, player, EntityTypes.COW);
        double fraction = sample.getDnaPercentage();
        helper.assertTrue(fraction >= 0 && fraction <= 1, "cow DNA outside 0 to 100 percent");
        helper.assertValueEqual(cow.getHealth(), 9.0F, "cow HP after one draw");
        helper.assertTrue(cow.getLastHurtByMob() == player, "the player caused the draw damage");
        helper.succeed();
    }

    /** Successive draws each cost one hit point and fill one syringe, including the fatal draw. */
    public static void tenDrawsInTenTicksKillATenHpCow(GameTestHelper helper) {
        var cow = helper.spawn(EntityTypes.COW, DRAW_POS);
        Player player = player(helper, COW_HP);
        var sequence = helper.startSequence();
        for (int i = 1; i <= COW_HP; i++) {
            int draws = i;
            sequence.thenExecuteAfter(
                    1,
                    () -> {
                        draw(player, cow);
                        helper.assertValueEqual(
                                cow.getHealth(),
                                (float) (COW_HP - draws),
                                "HP after draw " + draws);
                        int filled = samples(player).stream().mapToInt(ItemStack::getCount).sum();
                        helper.assertValueEqual(
                                filled, draws, "filled syringes after draw " + draws);
                    });
        }
        sequence.thenExecute(() -> helper.assertTrue(!cow.isAlive(), "cow survived ten draws"))
                .thenSucceed();
    }

    /** Zero configured damage still fills the syringe and leaves the donor at full health. */
    public static void aDamageOfZeroHurtsNoAnimal(GameTestHelper helper) {
        var cow = helper.spawn(EntityTypes.COW, DRAW_POS);
        Player player = player(helper, 1);
        float before = cow.getHealth();
        ModConfigSpec.DoubleValue damage =
                NublarConfig.COMMON_SPEC.getValues().get("sequencer.syringe_damage");
        double previous = damage.getAsDouble();
        try {
            damage.set(0.0);
            draw(player, cow);
        } finally {
            damage.set(previous);
        }
        onlySample(helper, player, EntityTypes.COW);
        helper.assertValueEqual(cow.getHealth(), before, "cow HP with zero draw damage");
        helper.assertTrue(cow.getLastHurtByMob() == null, "zero damage registered an attacker");
        helper.succeed();
    }

    /** An empty-handed allay gives a zero-percent sample of itself and takes draw damage. */
    public static void anAllayDrawGivesNoUsableDna(GameTestHelper helper) {
        assertNoDnaDraw(helper, EntityTypes.ALLAY);
        helper.succeed();
    }

    /** Each mob without a row gives a sample of its own type with zero usable DNA. */
    public static void aStriderATadpoleAHappyGhastAndASulfurCubeGiveNoUsableDna(
            GameTestHelper helper) {
        assertNoDnaDraw(helper, EntityTypes.STRIDER);
        assertNoDnaDraw(helper, EntityTypes.TADPOLE);
        assertNoDnaDraw(helper, EntityTypes.HAPPY_GHAST);
        assertNoDnaDraw(helper, EntityTypes.SULFUR_CUBE);
        helper.succeed();
    }

    private static void assertNoDnaDraw(
            GameTestHelper helper, EntityType<? extends LivingEntity> type) {
        var mob = helper.spawn(type, DRAW_POS);
        Player player = player(helper, 2);
        float before = mob.getHealth();
        draw(player, mob);
        assertEmptySyringes(helper, player, 1);
        helper.assertValueEqual(
                onlySample(helper, player, type).getDnaPercentage(), 0.0, "DNA of " + type);
        helper.assertTrue(mob.getHealth() < before, type + " took no draw damage");
    }

    /** A trader llama contributes to the same DNA entry as a llama. */
    public static void aTraderLlamaGivesLlamaDna(GameTestHelper helper) {
        Player player = player(helper, 1);
        draw(player, helper.spawn(EntityTypes.TRADER_LLAMA, DRAW_POS));
        onlySample(helper, player, EntityTypes.LLAMA);
        helper.succeed();
    }

    /** Even at equal yields, the two parrot colours keep different sample components. */
    public static void twoParrotColoursGiveSyringesThatDoNotStack(GameTestHelper helper) {
        var parrot = helper.spawn(EntityTypes.PARROT, DRAW_POS);
        ItemStack red = parrotDraw(helper, parrot, Parrot.Variant.RED_BLUE);
        ItemStack blue = parrotDraw(helper, parrot, Parrot.Variant.BLUE);
        helper.assertTrue(
                !ItemStack.isSameItemSameComponents(red, blue), "different parrot colours stack");
        helper.succeed();
    }

    private static ItemStack parrotDraw(
            GameTestHelper helper, Parrot parrot, Parrot.Variant colour) {
        parrot.setComponent(DataComponents.PARROT_VARIANT, colour);
        Player player = player(helper, 1);
        draw(player, parrot);
        DNAData sample = onlySample(helper, player, EntityTypes.PARROT).copy();
        helper.assertValueEqual(
                sample.getVariant(), colour.getSerializedName(), "sample parrot colour");
        ItemStack equalYield = samples(player).getFirst().copy();
        sample.setDnaPercentage(0.5);
        sample.saveTo(equalYield);
        return equalYield;
    }

    /** The cat's registered breed is stored on its sample. */
    public static void aCatDrawKeepsItsBreed(GameTestHelper helper) {
        var cat = helper.spawn(EntityTypes.CAT, DRAW_POS);
        Player player = player(helper, 1);
        draw(player, cat);
        helper.assertValueEqual(
                onlySample(helper, player, EntityTypes.CAT).getVariant(),
                cat.getVariant().getRegisteredName(),
                "sample cat breed");
        helper.succeed();
    }

    /** Ineligible targets leave the syringe in hand and take no damage. */
    public static void aMinecartAnArmorStandAndAPlayerGiveNothing(GameTestHelper helper) {
        Player player = player(helper, 1);
        var cart = helper.spawn(EntityTypes.MINECART, DRAW_POS);
        float damage = cart.getDamage();
        draw(player, cart);
        helper.assertValueEqual(cart.getDamage(), damage, "minecart damage");
        assertEmptySyringes(helper, player, 1);
        assertNoDraw(helper, player, helper.spawn(EntityTypes.ARMOR_STAND, DRAW_POS));
        assertNoDraw(helper, player, player(helper, 0));
        helper.succeed();
    }

    /** A dinosaur gives no sample and still obeys its owner's sit and stand commands. */
    public static void aDinosaurGivesNothing(GameTestHelper helper) {
        Player owner = player(helper, 1);
        TamableAnimal dinosaur = helper.spawn(EntityInit.VELOCIRAPTOR.get(), DRAW_POS);
        assertNoDraw(helper, owner, dinosaur);

        dinosaur.tame(owner);
        assertNoDraw(helper, owner, dinosaur);
        helper.assertTrue(dinosaur.isOrderedToSit(), "owner's syringe click should order a sit");
        assertNoDraw(helper, owner, dinosaur);
        helper.assertTrue(!dinosaur.isOrderedToSit(), "second syringe click should order a stand");
        helper.succeed();
    }

    private static void assertNoDraw(GameTestHelper helper, Player player, LivingEntity target) {
        float before = target.getHealth();
        draw(player, target);
        assertEmptySyringes(helper, player, 1);
        helper.assertTrue(samples(player).isEmpty(), "ineligible target produced a sample");
        helper.assertValueEqual(target.getHealth(), before, "ineligible target HP");
    }

    /** With no inventory slot available, exactly one filled syringe drops at the player. */
    public static void aFullInventoryDropsTheFilledSyringe(GameTestHelper helper) {
        Player player = player(helper, 2);
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            if (slot != player.getInventory().getSelectedSlot()) {
                player.getInventory().setItem(slot, new ItemStack(Items.STONE));
            }
        }
        draw(player, helper.spawn(EntityTypes.COW, DRAW_POS));
        assertEmptySyringes(helper, player, 1);
        helper.assertTrue(samples(player).isEmpty(), "filled syringe in a full inventory");
        var drops = helper.findEntities(EntityTypes.ITEM, 3, 2, 3, 5);
        helper.assertValueEqual(drops.size(), 1, "dropped items near the player");
        assertSample(helper, drops.getFirst().getItem(), EntityTypes.COW);
        helper.succeed();
    }

    private static Player player(GameTestHelper helper, int count) {
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, DRAW_POS);
        player.setItemInHand(HAND, new ItemStack(ItemInit.SYRINGE.get(), count));
        return player;
    }

    private static void draw(Player player, Entity target) {
        player.interactOn(target, HAND, Vec3.ZERO);
    }

    private static List<ItemStack> samples(Player player) {
        return player.getInventory().getNonEquipmentItems().stream()
                .filter(stack -> stack.has(DataComponentInit.DNA_DATA.get()))
                .toList();
    }

    private static DNAData onlySample(GameTestHelper helper, Player player, EntityType<?> type) {
        var filled = samples(player);
        helper.assertValueEqual(filled.size(), 1, "sample stacks after drawing from " + type);
        return assertSample(helper, filled.getFirst(), type);
    }

    private static DNAData assertSample(
            GameTestHelper helper, ItemStack stack, EntityType<?> type) {
        helper.assertTrue(stack.is(ItemInit.SYRINGE.get()), "sample item is a syringe");
        helper.assertValueEqual(stack.getCount(), 1, "filled syringe count");
        DNAData sample = DNAData.fromStack(stack);
        helper.assertValueEqual(sample.getSource(), DnaSource.SYRINGE, "sample source");
        helper.assertValueEqual(sample.getEntityType(), type, "sample species");
        return sample;
    }

    private static void assertEmptySyringes(GameTestHelper helper, Player player, int count) {
        ItemStack held = player.getItemInHand(HAND);
        helper.assertTrue(
                held.is(ItemInit.SYRINGE.get()) && !held.has(DataComponentInit.DNA_DATA.get()),
                "hand should still contain empty syringes");
        helper.assertValueEqual(held.getCount(), count, "empty syringes in hand");
    }
}
