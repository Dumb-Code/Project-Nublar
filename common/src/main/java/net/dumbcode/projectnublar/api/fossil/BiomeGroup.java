package net.dumbcode.projectnublar.api.fossil;

import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

/** Immutable fossil biome groups shared by species validation and world generation. */
public enum BiomeGroup implements StringRepresentable {
    DESERT, BADLANDS, PLAINS, FOREST, TAIGA, HILLS, SWAMP, RIVER, CAVES;

    /** Biomes excluded from every fossil group, including groups added by a data pack. */
    public static final TagKey<Biome> NONE = fossilTag("none");

    private static final List<BiomeGroup> PRIORITY =
            List.of(CAVES, HILLS, DESERT, BADLANDS, PLAINS, FOREST, TAIGA, SWAMP, RIVER);

    private final String serializedName = name().toLowerCase(Locale.ROOT);
    private final TagKey<Biome> tag = fossilTag(serializedName);

    private static TagKey<Biome> fossilTag(String name) {
        return TagKey.create(Registries.BIOME, Constants.modLoc("fossil_group/" + name));
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }

    /** Returns the data pack tag that supplies this group's members. */
    public TagKey<Biome> tag() {
        return tag;
    }

    /** Returns the group named in a species file, or null for an unknown name. */
    public static @Nullable BiomeGroup byName(String name) {
        for (BiomeGroup group : PRIORITY) {
            if (group.serializedName.equals(name)) {
                return group;
            }
        }
        return null;
    }

    /** Returns the highest-priority group, or null for an excluded or unlisted biome. */
    public static @Nullable BiomeGroup of(Holder<Biome> biome) {
        if (biome.is(NONE)) {
            return null;
        }
        for (int i = 0; i < PRIORITY.size(); i++) {
            BiomeGroup group = PRIORITY.get(i);
            if (biome.is(group.tag)) {
                return group;
            }
        }
        return null;
    }
}
