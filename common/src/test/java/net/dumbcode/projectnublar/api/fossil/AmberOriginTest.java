package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class AmberOriginTest {
    @Test
    void codecRoundTrip() {
        var origin = new AmberOrigin(DepthBand.JURASSIC, BiomeGroup.RIVER);
        var encoded = AmberOrigin.CODEC.encodeStart(JsonOps.INSTANCE, origin).getOrThrow();
        assertEquals("jurassic", encoded.getAsJsonObject().get("depth_band").getAsString());
        assertEquals("river", encoded.getAsJsonObject().get("biome_group").getAsString());
        assertEquals(origin, AmberOrigin.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow());
    }

    @Test
    void theBiomeRoundTripsAndOlderAmberHasNone() {
        var lush = Identifier.withDefaultNamespace("lush_caves");
        var origin = new AmberOrigin(DepthBand.JURASSIC, BiomeGroup.CAVES, Optional.of(lush));
        var encoded = AmberOrigin.CODEC.encodeStart(JsonOps.INSTANCE, origin).getOrThrow();
        assertEquals("minecraft:lush_caves", encoded.getAsJsonObject().get("biome").getAsString());
        assertEquals(origin, AmberOrigin.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow());

        encoded.getAsJsonObject().remove("biome");
        assertEquals(new AmberOrigin(DepthBand.JURASSIC, BiomeGroup.CAVES),
                AmberOrigin.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow());
    }

    @Test
    void anUnknownBandFailsToDecode() {
        var json = new JsonObject();
        json.addProperty("depth_band", "unknown");
        json.addProperty("biome_group", "river");
        assertTrue(AmberOrigin.CODEC.parse(JsonOps.INSTANCE, json).error().isPresent());
    }
}
