package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.sequencer.SequencerRenderer;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The body, glass and light colours of the idle block model and the renderer. */
class MachineDyeTintTest {
    private static final BlockPos MASTER = new BlockPos(4, -60, 0);
    private static final float HOUSING_SHADE = 0.934F;
    private static final boolean LIT = false;
    private static final boolean UNLIT = true;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void noColourDrawsNothing() {
        assertEquals(0, MachineDyeTint.bodyTint(null, LIT, HOUSING_SHADE));
        assertEquals(0, MachineDyeTint.bodyTint(null, UNLIT, HOUSING_SHADE));
    }

    @Test
    void withPowerEachDyeShowsItsColour() {
        for (DyeColor colour : DyeColor.values()) {
            assertEquals(
                    ARGB.opaque(colour.getTextureDiffuseColor()),
                    MachineDyeTint.bodyTint(colour, LIT, HOUSING_SHADE),
                    colour.getName());
        }
    }

    @Test
    void withoutPowerTheDyeIsDarkerByTheHousingShade() {
        for (DyeColor colour : DyeColor.values()) {
            int lit = MachineDyeTint.bodyTint(colour, LIT, HOUSING_SHADE);
            int unlit = MachineDyeTint.bodyTint(colour, UNLIT, SequencerRenderer.UNLIT_SHADE);
            assertEquals(ARGB.scaleRGB(lit, HOUSING_SHADE), unlit, colour.getName());
            assertEquals(0xFF, ARGB.alpha(unlit), colour.getName());
        }
    }

    @Test
    void theBlockTintReadsTheCache() {
        MachineDyeCache cache = new MachineDyeCache();
        MachineDyeTint tint =
                MachineDyeTint.body(cache, HOUSING_SHADE, BlockStateProperties.POWERED);
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState lever = Blocks.LEVER.defaultBlockState();

        assertEquals(0, tint.colorInWorld(stone, null, MASTER), "no colour yet");
        cache.put(MASTER, new MachineDye(DyeColor.CYAN, DyeColor.RED));
        int lit = ARGB.opaque(DyeColor.CYAN.getTextureDiffuseColor());
        assertEquals(lit, tint.colorInWorld(stone, null, MASTER.mutable()));
        assertEquals(ARGB.scaleRGB(lit, HOUSING_SHADE), tint.colorInWorld(lever, null, MASTER));
        BlockState powered = lever.setValue(BlockStateProperties.POWERED, true);
        assertEquals(lit, tint.colorInWorld(powered, null, MASTER));
        assertEquals(0, tint.color(stone), "a machine drawn with no level shows no dye");
    }

    @Test
    void particlesKeepTheTexture() {
        MachineDyeCache cache = new MachineDyeCache();
        MachineDyeTint body = MachineDyeTint.body(cache, HOUSING_SHADE, MachineBlock.POWERED);
        MachineDyeTint glass = MachineDyeTint.glass(cache);
        cache.put(MASTER, new MachineDye(DyeColor.RED, DyeColor.BLUE));
        BlockState state = Blocks.STONE.defaultBlockState();

        assertEquals(-1, body.colorAsTerrainParticle(state, null, MASTER));
        assertEquals(-1, body.colorAsTerrainParticle(state, null, MASTER.above()));
        assertEquals(-1, glass.colorAsTerrainParticle(state, null, MASTER));
        assertEquals(-1, glass.colorAsTerrainParticle(state, null, MASTER.above()));
    }

    @Test
    void thePowerValueIsTheTintsOnlyBlockStateInput() {
        MachineDyeTint tint =
                MachineDyeTint.body(new MachineDyeCache(), HOUSING_SHADE, MachineBlock.POWERED);
        assertEquals(Set.of(MachineBlock.POWERED), tint.relevantProperties());
    }

    @Test
    void aShadeOfOneNeverDarkens() {
        for (DyeColor colour : DyeColor.values()) {
            assertEquals(
                    ARGB.opaque(colour.getTextureDiffuseColor()),
                    MachineDyeTint.bodyTint(colour, UNLIT, 1.0F),
                    colour.getName());
        }
    }

    @Test
    void withNoPoweredPropertyNoPropertyIsRelevant() {
        MachineDyeCache cache = new MachineDyeCache();
        MachineDyeTint tint = MachineDyeTint.body(cache, HOUSING_SHADE, null);
        cache.put(MASTER, new MachineDye(DyeColor.RED, null));

        assertTrue(tint.relevantProperties().isEmpty());
        assertEquals(
                ARGB.opaque(DyeColor.RED.getTextureDiffuseColor()),
                tint.colorInWorld(Blocks.LEVER.defaultBlockState(), null, MASTER));
    }

    @Test
    void theGlassColourHasThirtyPercentAlpha() {
        MachineDyeCache cache = new MachineDyeCache();
        MachineDyeTint glass = MachineDyeTint.glass(cache);
        cache.put(MASTER, new MachineDye(DyeColor.RED, DyeColor.BLUE));

        int tint = glass.colorInWorld(Blocks.LEVER.defaultBlockState(), null, MASTER);
        assertEquals(77, ARGB.alpha(tint));
        assertEquals(ARGB.color(77, DyeColor.BLUE.getTextureDiffuseColor()), tint);
        assertEquals(MachineDyeTint.glassTint(DyeColor.BLUE), tint);
        assertTrue(glass.relevantProperties().isEmpty());
    }

    @Test
    void noGlassColourHasNoAlpha() {
        MachineDyeCache cache = new MachineDyeCache();
        cache.put(MASTER, new MachineDye(DyeColor.RED, null));
        MachineDyeTint glass = MachineDyeTint.glass(cache);
        BlockState state = Blocks.STONE.defaultBlockState();

        assertEquals(0, MachineDyeTint.glassTint(null));
        assertEquals(0, glass.colorInWorld(state, null, MASTER));
        assertEquals(0, glass.color(state));
    }

    @Test
    void aShadeIsWhiteOnlyForADyeOfItsSet() {
        MachineDyeCache cache = new MachineDyeCache();
        MachineDyeTint shade = MachineDyeTint.shade(cache, Set.of(DyeColor.RED, DyeColor.BLUE));
        BlockState state = Blocks.LEVER.defaultBlockState();

        cache.put(MASTER, new MachineDye(DyeColor.RED, null));
        assertEquals(0xFFFFFFFF, shade.colorInWorld(state, null, MASTER));
        cache.put(MASTER, new MachineDye(DyeColor.BLUE, DyeColor.CYAN));
        assertEquals(0xFFFFFFFF, shade.colorInWorld(state, null, MASTER));
        cache.put(MASTER, new MachineDye(DyeColor.CYAN, DyeColor.RED));
        assertEquals(0, shade.colorInWorld(state, null, MASTER));
        assertTrue(shade.relevantProperties().isEmpty());
    }

    @Test
    void aShadeWithNoBodyColourHasNoAlpha() {
        MachineDyeCache cache = new MachineDyeCache();
        MachineDyeTint shade = MachineDyeTint.shade(cache, Set.of(DyeColor.RED));
        BlockState state = Blocks.STONE.defaultBlockState();

        assertEquals(0, shade.colorInWorld(state, null, MASTER));
        cache.put(MASTER, new MachineDye(null, DyeColor.RED));
        assertEquals(0, shade.colorInWorld(state, null, MASTER));
        assertEquals(0, shade.color(state));
    }
}
