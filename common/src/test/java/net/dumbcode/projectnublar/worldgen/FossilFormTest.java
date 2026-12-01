package net.dumbcode.projectnublar.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.config.NublarConfig;
import org.junit.jupiter.api.Test;

class FossilFormTest {
    @Test
    void onlyTheSkeletonClusterIsASkeleton() {
        for (FossilForm form : FossilForm.values()) {
            assertEquals(form == FossilForm.SKELETON_CLUSTER, form.skeleton());
        }
    }

    @Test
    void codecNames() {
        var names = List.of("single_ore", "small_cluster", "skeleton_cluster");
        assertEquals(names.size(), FossilForm.values().length);
        for (FossilForm form : FossilForm.values()) {
            String name = names.get(form.ordinal());
            assertEquals(name, form.configKey());
            assertEquals(form, FossilForm.CODEC.parse(JsonOps.INSTANCE,
                    new JsonPrimitive(name)).getOrThrow());
            assertEquals(new JsonPrimitive(name),
                    FossilForm.CODEC.encodeStart(JsonOps.INSTANCE, form).getOrThrow());
        }
    }

    @Test
    void everyFormHasAVeinSizeAndTheThreePlacedFormsAnOreRarity() {
        TestBootstrap.ensure();
        var spec = NublarConfig.COMMON_SPEC.getSpec();
        for (FossilForm form : FossilForm.values()) {
            assertTrue(spec.contains("fossils.vein_size." + form.configKey()));
            assertTrue(spec.contains("fossils.ore_rarity." + form.configKey()));
        }
    }
}
