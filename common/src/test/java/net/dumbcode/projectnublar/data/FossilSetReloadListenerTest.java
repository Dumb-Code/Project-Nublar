package net.dumbcode.projectnublar.data;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.FossilSet;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.InactiveProfiler;
import org.junit.jupiter.api.Test;

/** Checks which pack the fossil set listener names for a broken override. */
class FossilSetReloadListenerTest {
    @Test
    void twoPacksHoldTheSameFileAndTheLineNamesThePackThatWins() {
        TestBootstrap.ensure();
        Map<Identifier, JsonElement> before = new HashMap<>();
        FossilSetReloadListener.sets()
                .forEach((id, set) ->
                        before.put(
                                id,
                                FossilSet.CODEC.encodeStart(JsonOps.INSTANCE, set).getOrThrow()));
        String good =
                """
                {"pieces":[{"piece":"ribcage","weight":1,"quantity_max":1}]}
                """;
        var listener = new FossilSetReloadListener();
        try {
            WeightClassReloadTest.assertPackError(
                    "fossil_sets",
                    Constants.modLoc("cow"),
                    good,
                    good.replace("weight", "weigth"),
                    (files, packs) -> listener.apply(files, packs, InactiveProfiler.INSTANCE));
        } finally {
            listener.apply(before, ResourceManager.Empty.INSTANCE, InactiveProfiler.INSTANCE);
        }
    }
}
