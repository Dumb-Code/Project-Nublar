package net.dumbcode.projectnublar.worldgen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class VeinBiomesTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aCaveWithAForestTagStillFollowsTheSurface() {
        var forest = BiomeGroup.FOREST.tag();
        assertFalse(VeinBiomes.followsSurface(new TaggedBiome(Set.of(forest))));
        assertTrue(VeinBiomes.followsSurface(new TaggedBiome(Set.of(forest, caveTag()))));
    }

    @Test
    void excludedAndFossilCavesNeverReadTheSurface() {
        var cave = caveTag();
        assertTrue(VeinBiomes.followsSurface(new TaggedBiome(Set.of(cave))));
        assertFalse(VeinBiomes.followsSurface(new TaggedBiome(Set.of(cave, BiomeGroup.NONE))));
        var caves = BiomeGroup.CAVES.tag();
        assertFalse(VeinBiomes.followsSurface(new TaggedBiome(Set.of(cave, caves))));
    }

    private static TagKey<Biome> caveTag() {
        return TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("c", "is_cave"));
    }

    private static final class TaggedBiome extends Holder.Reference<Biome> {
        private final Set<TagKey<Biome>> tags;

        TaggedBiome(Set<TagKey<Biome>> tags) {
            super(Type.STAND_ALONE, new HolderOwner<Biome>() {}, null, null);
            this.tags = Set.copyOf(tags);
        }

        @Override
        public boolean is(TagKey<Biome> tag) {
            return tags.contains(tag);
        }
    }
}
