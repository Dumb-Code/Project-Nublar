package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.sequencer.SequencerRenderer;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The generator's opaque block tint and the renderer's optional overlays. */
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
        MachineDyeTint tint = MachineDyeTint.body(cache);
        BlockState stone = Blocks.STONE.defaultBlockState();
        assertEquals(-1, tint.colorInWorld(stone, null, MASTER), "no colour yet");
        cache.put(MASTER, new MachineDye(DyeColor.CYAN, null));
        int lit = ARGB.opaque(DyeColor.CYAN.getTextureDiffuseColor());
        assertEquals(lit, tint.colorInWorld(stone, null, MASTER.mutable()));
        cache.put(MASTER, MachineDye.NONE);
        assertEquals(-1, tint.colorInWorld(stone, null, MASTER), "washed");
        assertEquals(-1, tint.color(stone), "no level");
    }

    @Test
    void particlesKeepTheTexture() {
        MachineDyeCache cache = new MachineDyeCache();
        MachineDyeTint body = MachineDyeTint.body(cache);
        cache.put(MASTER, new MachineDye(DyeColor.RED, null));
        BlockState state = Blocks.STONE.defaultBlockState();

        assertEquals(-1, body.colorAsTerrainParticle(state, null, MASTER));
        assertEquals(-1, body.colorAsTerrainParticle(state, null, MASTER.above()));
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
        MachineDyeTint tint = MachineDyeTint.body(cache);
        cache.put(MASTER, new MachineDye(DyeColor.RED, null));

        assertTrue(tint.relevantProperties().isEmpty());
        assertEquals(
                ARGB.opaque(DyeColor.RED.getTextureDiffuseColor()),
                tint.colorInWorld(Blocks.LEVER.defaultBlockState(), null, MASTER));
    }

    @Test
    void theGlassColourHasThirtyPercentAlpha() {
        int tint = MachineDyeTint.glassTint(DyeColor.BLUE);
        assertEquals(77, ARGB.alpha(tint));
        assertEquals(ARGB.color(77, DyeColor.BLUE.getTextureDiffuseColor()), tint);
    }

    @Test
    void noGlassColourSkipsTheRendererPass() {
        assertEquals(0, MachineDyeTint.glassTint(null));
    }

    @Test
    void aGlassColourCannotTintTheGenerator() {
        MachineDyeCache cache = new MachineDyeCache();
        cache.put(MASTER, new MachineDye(null, DyeColor.RED));
        var tint = MachineDyeTint.body(cache);
        assertEquals(-1, tint.colorInWorld(Blocks.STONE.defaultBlockState(), null, MASTER));
    }
}
