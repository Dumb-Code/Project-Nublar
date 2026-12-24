package net.dumbcode.projectnublar.api.fossil;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.PigmentClass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The biomes that favour a pigment condition, and the fossils and amber that remember them. A clone
 * with much DNA from the badlands is more often red. A data pack can add its own biomes to the five
 * tags ({@link #tag}). A fossil from any other biome counts by its {@link BiomeGroup} ({@link
 * #classOfGroup}).
 */
public final class PigmentBiomes {
    /** The class of a biome with two of the tags is the first of them in this list. */
    private static final List<PigmentClass> PRIORITY =
            List.of(
                    PigmentClass.WHITE,
                    PigmentClass.DARK,
                    PigmentClass.RED,
                    PigmentClass.PALE,
                    PigmentClass.SHIFTS);

    private static final Map<PigmentClass, TagKey<Biome>> TAGS = tags();

    private PigmentBiomes() {
        throw new AssertionError("No instances");
    }

    private static Map<PigmentClass, TagKey<Biome>> tags() {
        Map<PigmentClass, TagKey<Biome>> tags = new EnumMap<>(PigmentClass.class);
        for (PigmentClass favouring : PRIORITY) {
            Identifier id = Constants.modLoc("pigment/" + favouring.getSerializedName());
            tags.put(favouring, TagKey.create(Registries.BIOME, id));
        }
        return tags;
    }

    /** Returns the data pack tag that holds the biomes of a class. */
    public static TagKey<Biome> tag(PigmentClass favouring) {
        return TAGS.get(Objects.requireNonNull(favouring, "favouring"));
    }

    /** Returns the class of a biome by its tags, or null for a biome that favours no condition. */
    public static @Nullable PigmentClass classOf(Holder<Biome> biome) {
        for (PigmentClass favouring : PRIORITY) {
            if (biome.is(tag(favouring))) {
                return favouring;
            }
        }
        return null;
    }

    /**
     * Returns the class of a biome that a fossil remembers.
     *
     * @param registries the registries of the server, which hold the tags
     * @param biome the id of the biome
     * @return the class, or null for a biome that favours no condition or that is not in the game
     */
    public static @Nullable PigmentClass classOfId(
            HolderLookup.Provider registries, Identifier biome) {
        return registries
                .get(ResourceKey.create(Registries.BIOME, biome))
                .map(PigmentBiomes::classOf)
                .orElse(null);
    }

    /**
     * Returns the class that the fossils of a biome group favour when they remember no biome, or
     * null for the plains, the hills and the caves.
     */
    public static @Nullable PigmentClass classOfGroup(BiomeGroup group) {
        return switch (group) {
            case TAIGA -> PigmentClass.WHITE;
            case FOREST -> PigmentClass.DARK;
            case BADLANDS -> PigmentClass.RED;
            case DESERT -> PigmentClass.PALE;
            case SWAMP, RIVER -> PigmentClass.SHIFTS;
            case PLAINS, HILLS, CAVES -> null;
        };
    }

    /**
     * Returns the tooltip line for the origin of a fossil, amber or DNA sample: "Caves", or "Caves:
     * Lush Caves" when it remembers its biome. So a player sees why two cave fossils do not stack.
     * The vanilla biome with the name of its group shows once: "Desert". A biome with no name in
     * the player's language shows its id, as in vanilla's biome list.
     *
     * @param group the biome group
     * @param biome the id of the remembered biome, or null for none
     */
    public static Component originLine(BiomeGroup group, @Nullable Identifier biome) {
        Component groupName =
                Component.translatable("biome_group.projectnublar." + group.getSerializedName());
        if (biome == null
                || biome.equals(Identifier.withDefaultNamespace(group.getSerializedName()))) {
            return groupName;
        }
        return Component.translatable(
                "tooltip.projectnublar.group_and_biome",
                groupName,
                Component.translatableWithFallback(biome.toLanguageKey("biome"), biome.toString()));
    }

    /**
     * Returns the biome that the drop of a mined ore remembers.
     *
     * @param level the level of the ore
     * @param origin the position of the drop, or null for a drop with none
     * @param ofBlock the biome group of the ore block
     * @return the id of the biome, or null for a drop that remembers only its group
     */
    public static @Nullable Identifier storedAt(
            LevelReader level, @Nullable Vec3 origin, BiomeGroup ofBlock) {
        if (origin == null) {
            return null;
        }
        Holder<Biome> biome = level.getBiome(BlockPos.containing(origin));
        return biome.unwrapKey()
                .map(key -> stored(key.identifier(), classOf(biome), BiomeGroup.of(biome), ofBlock))
                .orElse(null);
    }

    /**
     * Returns the biome that a fossil remembers: the one that it lies in, when that biome favours a
     * condition and the ore block is of its group. So an ore that a player moved to another biome
     * group gives the same fossil as before, and the fossils of each other biome still stack.
     *
     * @param biome the id of the biome at the ore
     * @param favouring the class of that biome, or null for none
     * @param group the fossil group of that biome, or null for none
     * @param ofBlock the biome group of the ore block
     * @return {@code biome}, or null for a fossil that remembers only its group
     */
    public static @Nullable Identifier stored(
            Identifier biome,
            @Nullable PigmentClass favouring,
            @Nullable BiomeGroup group,
            BiomeGroup ofBlock) {
        return favouring != null && group == ofBlock ? biome : null;
    }
}
