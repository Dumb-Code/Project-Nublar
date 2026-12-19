package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link LayerColour}: its bounds, its save form, its saturated colour and the one ARGB tint that a
 * grey mask is multiplied by while a shader pack draws.
 */
class LayerColourTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aPercentOutsideZeroToOneHundredIsRefused() {
        assertThrows(
                IllegalArgumentException.class, () -> new LayerColour(0x123456, 101, 100, 100));
        assertThrows(IllegalArgumentException.class, () -> new LayerColour(0x123456, 100, -1, 100));
        assertThrows(
                IllegalArgumentException.class, () -> new LayerColour(0x123456, 100, 100, 101));
        assertThrows(
                IllegalArgumentException.class, () -> new LayerColour(0x1000000, 100, 100, 100));
        assertThrows(IllegalArgumentException.class, () -> new LayerColour(-1, 100, 100, 100));
        new LayerColour(0, 0, 0, 0);
        new LayerColour(0xFFFFFF, 100, 100, 100);
    }

    /** The legacy colour picker sent the opaque colour; a plain colour gives the same tint. */
    @Test
    void aPlainColourGivesTheOpaqueColour() {
        assertEquals(0xFF123456, LayerColour.of(0x123456).argb());
        assertEquals(
                0xFF123456,
                LayerColour.of(0x80123456).argb(),
                "the alpha of the argument is dropped");
    }

    /** An unset layer gives the value that the old 8-slot list held for a layer with no colour. */
    @Test
    void anUnsetLayerGivesTodaysDefaultTint() {
        assertEquals(0x00FFFFFF, LayerColour.UNSET.argb());
        assertTrue(LayerColour.UNSET.isUnset());
        assertFalse(LayerColour.of(0xFFFFFF).isUnset(), "a white pick is a colour");
    }

    @Test
    void saturationPullsTheColourTowardItsGrey() {
        int grey = new LayerColour(0xFF0000, 0, 100, 100).argb();
        assertEquals(0xFF4C4C4C, grey, "the grey of pure red, by the vanilla greyscale weights");
        int half = new LayerColour(0xFF0000, 50, 100, 100).argb();
        assertTrue((half >> 16 & 0xFF) > 0x4C && (half >> 16 & 0xFF) < 0xFF, "half way between");
    }

    /** The shader path packs the saturated colour; the shader-pack path goes on to the tint. */
    @Test
    void saturatedRgbIsTheFirstStepOfArgb() {
        for (int saturation = 0; saturation <= 100; saturation += 25) {
            LayerColour full = new LayerColour(0xC08040, saturation, 100, 100);
            assertEquals(0xFF000000 | full.saturatedRgb(), full.argb(), saturation + " %");
            assertEquals(
                    full.saturatedRgb(),
                    new LayerColour(0xC08040, saturation, 30, 10).saturatedRgb(),
                    "the opacity and the tint strength change nothing");
        }
        assertEquals(0xC08040, LayerColour.of(0xC08040).saturatedRgb());
        assertEquals(0x4C4C4C, new LayerColour(0xFF0000, 0, 100, 100).saturatedRgb());
    }

    @Test
    void tintStrengthPullsTheColourTowardWhite() {
        assertEquals(0xFFFFFFFF, new LayerColour(0x123456, 100, 100, 0).argb(), "no tint");
        int half = new LayerColour(0x000000, 100, 100, 50).argb();
        assertEquals(0xFF7F7F7F, half, "half way from white to black, by the vanilla sRGB lerp");
    }

    /** A grey mask has lost the painted colour, so 0 % goes back to that and not to white. */
    @Test
    void theTintOfAMaskGoesFromThePaintedColourToTheColour() {
        int painted = 0x6D553C;

        assertEquals(0xFF6D553C, new LayerColour(0x123456, 100, 100, 0).argb(painted));
        assertEquals(0xFF123456, new LayerColour(0x123456, 100, 100, 100).argb(painted));
        assertEquals(0x7F6D553C, new LayerColour(0x123456, 100, 50, 0).argb(painted));
    }

    @Test
    void opacityIsTheAlpha() {
        assertEquals(0x00, new LayerColour(0x123456, 100, 0, 100).argb() >>> 24);
        assertEquals(0x7F, new LayerColour(0x123456, 100, 50, 100).argb() >>> 24);
        assertEquals(0xFF, new LayerColour(0x123456, 100, 100, 100).argb() >>> 24);
    }

    @Test
    void theSaveRoundTrips() {
        LayerColour colour = new LayerColour(0xABCDEF, 40, 60, 80);
        CompoundTag tag =
                (CompoundTag) LayerColour.CODEC.encodeStart(NbtOps.INSTANCE, colour).getOrThrow();
        assertEquals(colour, LayerColour.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow());
        assertEquals(
                LayerColour.UNSET,
                LayerColour.CODEC
                        .parse(
                                NbtOps.INSTANCE,
                                LayerColour.CODEC
                                        .encodeStart(NbtOps.INSTANCE, LayerColour.UNSET)
                                        .getOrThrow())
                        .getOrThrow());
    }

    /** A colour that the server moved away from its donor swatch saves the swatch beside it. */
    @Test
    void theSwatchRoundTripsAndAnOldEntryHasNone() {
        LayerColour moved = LayerColour.of(0x3A6B2C).withSwatch(0x2E5A1C);
        CompoundTag tag =
                (CompoundTag) LayerColour.CODEC.encodeStart(NbtOps.INSTANCE, moved).getOrThrow();
        assertEquals(moved, LayerColour.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow());
        assertEquals(LayerColour.of(0x2E5A1C), moved.picked());

        tag.remove("swatch");
        LayerColour old = LayerColour.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
        assertEquals(LayerColour.of(0x3A6B2C), old);
        assertEquals(Optional.empty(), old.swatch());
        assertEquals(
                tag,
                LayerColour.CODEC.encodeStart(NbtOps.INSTANCE, old).getOrThrow(),
                "a colour with no swatch saves as before");
        tag.putInt("swatch", 0x1000000);
        assertTrue(LayerColour.CODEC.parse(NbtOps.INSTANCE, tag).isError());
    }

    @Test
    void aSavedPercentAboveOneHundredIsRefusedAtDecode() {
        CompoundTag tag =
                (CompoundTag)
                        LayerColour.CODEC
                                .encodeStart(NbtOps.INSTANCE, LayerColour.of(0x123456))
                                .getOrThrow();
        tag.putInt("opacity", 101);
        assertTrue(LayerColour.CODEC.parse(NbtOps.INSTANCE, tag).isError());
    }
}
