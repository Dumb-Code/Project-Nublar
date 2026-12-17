package net.dumbcode.projectnublar.gametest.gene;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.gametest.AllVariantTubeGameTests;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.syringe.DonorRule;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;

/** The entities that have a DNA syringe or an embryo syringe in the creative tab. */
public final class SyringeTabGameTests {
    private static final List<EntityType<?>> SCRAPPED =
            List.of(
                    EntityTypes.ARMOR_STAND,
                    EntityTypes.MANNEQUIN,
                    EntityTypes.ZOMBIE_NAUTILUS,
                    EntityTypes.ZOMBIE,
                    EntityTypes.TRADER_LLAMA);

    private SyringeTabGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * The syringe tab has DNA syringes of every dinosaur and of every entity that a syringe draws
     * DNA from, the villager included, and of no other entity. The trader llama has none of its
     * own, because its sample is a llama sample. The donor of each embryo syringe is one of the
     * same entities.
     */
    public static void theSyringeTabHasOnlyDinosaursAndDonors(GameTestHelper helper) {
        Set<EntityType<?>> found = new HashSet<>();
        Set<EntityType<?>> embryoDonors = new HashSet<>();
        for (ItemStack stack :
                AllVariantTubeGameTests.contents(helper, CreativeTabInit.SYRINGE_TAB.get())) {
            DNAData sample = stack.get(DataComponentInit.DNA_DATA.get());
            if (sample != null) {
                found.add(sample.getEntityType());
            }
            if (stack.has(DataComponentInit.EMBRYO.get())) {
                embryoDonors.add(stack.get(DataComponentInit.EMBRYO_DONOR.get()));
            }
        }

        for (EntityType<?> type : SCRAPPED) {
            helper.assertFalse(found.contains(type), "a DNA syringe of " + type);
        }
        helper.assertTrue(found.contains(EntityTypes.VILLAGER), "no DNA syringe of the villager");

        Set<EntityType<?>> expected = AllVariantTubeGameTests.dinosaurs();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (DonorRule.isDonor(type) && DonorRule.donorType(type) == type) {
                expected.add(type);
            }
        }
        helper.assertValueEqual(found, expected, "entities of the DNA syringes");
        helper.assertFalse(embryoDonors.isEmpty(), "no embryo syringe");
        for (EntityType<?> donor : embryoDonors) {
            helper.assertTrue(expected.contains(donor), "an embryo syringe of " + donor);
        }
        helper.succeed();
    }
}
