package net.dumbcode.projectnublar.client.particle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Checks the tint read from the same item template that supplies the particle sprite. */
final class EggShellBitParticleTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensureItems();
    }

    @Test
    void theColourOfABitIsTheTintOfItsStack() {
        ItemStack stack = new ItemStack(Items.EGG);
        stack.set(
                DataComponents.CUSTOM_MODEL_DATA,
                new CustomModelData(List.of(), List.of(), List.of(), List.of(0xD8E8DC, 0xEAD9C9)));
        var template = ItemStackTemplate.fromNonEmptyStack(stack);
        assertEquals(0xD8E8DC, EggShellBitParticle.colour(template));
    }

    @Test
    void aStackWithNoTintGivesWhite() {
        assertEquals(0xFFFFFF, EggShellBitParticle.colour(new ItemStackTemplate(Items.EGG)));
        ItemStack stack = new ItemStack(Items.EGG);
        stack.set(
                DataComponents.CUSTOM_MODEL_DATA,
                new CustomModelData(List.of(1F), List.of(), List.of(), List.of()));
        var template = ItemStackTemplate.fromNonEmptyStack(stack);
        assertEquals(0xFFFFFF, EggShellBitParticle.colour(template));
    }
}
