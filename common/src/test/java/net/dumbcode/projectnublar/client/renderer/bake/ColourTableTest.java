package net.dumbcode.projectnublar.client.renderer.bake;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Each different colour of a layer is recoloured once, not once per texel. */
class ColourTableTest {
    @Test
    void aColourIsRecolouredOncePerPatchStrength() {
        List<String> calls = new ArrayList<>();
        ColourTable table =
                new ColourTable((argb, strength) -> {
                    calls.add(Integer.toHexString(argb) + "/" + strength);
                    return argb ^ strength;
                });

        for (int texel = 0; texel < 1_000; texel++) {
            assertEquals(0xFF102030, table.get(0xFF102030, 0));
            assertEquals(0xFF1020CF, table.get(0xFF102030, 255));
            assertEquals(0x1A000000, table.get(0x1A000000, 0));
        }

        assertEquals(List.of("ff102030/0", "ff102030/255", "1a000000/0"), calls);
    }
}
