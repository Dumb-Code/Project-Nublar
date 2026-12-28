package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** Common tags after the loader binds the block, item and entity type registries. */
public final class RelocationTagGameTests {
    private static final Identifier ORES = Identifier.fromNamespaceAndPath("c", "ores");
    private static final TagKey<Block> ORE_BLOCKS = TagKey.create(Registries.BLOCK, ORES);
    private static final TagKey<Item> ORE_ITEMS = TagKey.create(Registries.ITEM, ORES);

    private static final TagKey<EntityType<?>> CAPTURING =
            TagKey.create(
                    Registries.ENTITY_TYPE,
                    Identifier.fromNamespaceAndPath("c", "capturing_not_supported"));

    private RelocationTagGameTests() {
        throw new AssertionError();
    }

    /** Checks the loaded block states, including blocks registered outside BlockInit. */
    public static void everyNublarBlockWithABlockEntityIsInTheRelocationTag(GameTestHelper helper) {
        var tag =
                TagKey.create(
                        Registries.BLOCK,
                        Identifier.fromNamespaceAndPath("c", "relocation_not_supported"));
        for (var entry : BuiltInRegistries.BLOCK.entrySet()) {
            var id = entry.getKey().identifier();
            var state = entry.getValue().defaultBlockState();
            if (Constants.MODID.equals(id.getNamespace()) && state.hasBlockEntity()) {
                helper.assertTrue(state.is(tag), "Missing relocation protection for " + id);
            }
        }
        helper.succeed();
    }

    /** Checks both forms of every amber and fossil ore in each host stone. */
    public static void bothOresAreInTheCommonOreTag(GameTestHelper helper) {
        var amber = FossilBlocks.amberOres();
        var fossils = FossilBlocks.fossilOres();
        helper.assertTrue(!amber.isEmpty() && !fossils.isEmpty(), "Missing ore registrations");
        for (Block ore : amber) {
            assertOre(helper, ore);
        }
        for (Block ore : fossils) {
            assertOre(helper, ore);
        }
        helper.succeed();
    }

    /** No mod may pick up a dinosaur, a part of its body, a vehicle or a section of a vehicle. */
    public static void everyDinosaurIsInTheCapturingTag(GameTestHelper helper) {
        for (EntityType<?> dinosaur : EntityInit.dinosaurTypes()) {
            assertNotCapturable(helper, dinosaur);
        }
        assertNotCapturable(helper, EntityInit.DINOSAUR_PART.get());
        // By name: a class of this package that uses entity.vehicle closes a package cycle.
        for (String vehicle : List.of("jeep", "truck", "vehicle_section")) {
            assertNotCapturable(
                    helper, BuiltInRegistries.ENTITY_TYPE.getValue(Constants.modLoc(vehicle)));
        }
        helper.succeed();
    }

    private static void assertNotCapturable(GameTestHelper helper, EntityType<?> type) {
        helper.assertTrue(
                type.builtInRegistryHolder().is(CAPTURING),
                "Missing capture protection for " + EntityType.getKey(type));
    }

    private static void assertOre(GameTestHelper helper, Block ore) {
        helper.assertTrue(ore.defaultBlockState().is(ORE_BLOCKS), "Missing ore block " + ore);
        helper.assertTrue(new ItemStack(ore).is(ORE_ITEMS), "Missing ore item " + ore);
    }
}
