package net.dumbcode.projectnublar.data;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The clade of each entity, which the prey lists of the species files name. A dinosaur has the
 * {@code clade} of its species file. Any other entity type has the clade of the one entity type tag
 * {@code projectnublar:clade/<clade>} that lists it, so a data pack can put an animal of another
 * mod into a clade. The mod ships no such tag: players, villagers and vanilla animals have no
 * clade.
 *
 * <p>{@link ReloadHooks} calls {@link #rebuild(HolderLookup.Provider)} once after each data load. A
 * reload listener would be too early: vanilla binds the new tags after the listeners.
 *
 * <p>Thread-safe: the clades of the tags are one immutable map, published through one {@code
 * volatile} write.
 */
public final class CladeResolution {
    /**
     * The 16 clades of the prey table of the Tyrannosaurus card ({@code docs/codebase-analysis.md},
     * "Prey preferences on the card"). A prey list may name them also while no animal has them.
     */
    public static final Set<String> CARD_CLADES =
            Set.of(
                    "ceratopsia",
                    "ornithomimosaurid",
                    "ankylopollexia",
                    "hypsilophodontidae",
                    "pachycephalosaurid",
                    "sauropodomorpha",
                    "thyreophora",
                    "pterosauromorpha",
                    "compsognathidae",
                    "paraves",
                    "tetanurae",
                    "spinosauridae",
                    "allosauroidea",
                    "abelisauroidea",
                    "mosasauria",
                    "tyrannosauridae");

    private static final String TAG_FOLDER = "clade/";

    /** The clade of each entity type that takes it from a tag. */
    private static volatile Map<EntityType<?>, String> taggedClades = Map.of();

    private CladeResolution() {
        throw new AssertionError("No CladeResolution instances");
    }

    /**
     * Returns the clade of {@code target}: for a type with a species record the {@code clade} of
     * the current record, else the clade of its tag at the last data load. Two map look-ups at
     * most, with no allocation, so tick code may call it.
     *
     * <p>Server only, as {@link SpeciesRegistry#records()} is.
     *
     * @return the clade, or null for none
     */
    public static @Nullable String cladeOf(Entity target) {
        EntityType<?> type = target.getType();
        SpeciesData species = SpeciesRegistry.records().get(type);
        return species != null ? species.clade().orElse(null) : taggedClades.get(type);
    }

    /**
     * Reads the clade tags again and replaces every clade that came from a tag. The log gets one
     * warning for each of these faults:
     *
     * <ul>
     *   <li>a type with a species record is in a clade tag: the tag has no effect on it;
     *   <li>a type is in more than one clade tag: it gets no clade;
     *   <li>a species file has unknown names in its prey lists ({@link #unknownClades}): these
     *       names have no effect. A name is known when a loaded species has it as its clade, when a
     *       clade tag has it, or when it is one of the {@link #CARD_CLADES}.
     * </ul>
     *
     * <p>It reads species records and entity type tags only. NeoForge binds the item components
     * later.
     *
     * @param registries the registries of the data load, with their tags bound
     */
    public static void rebuild(HolderLookup.Provider registries) {
        rebuild(registries, line -> Constants.LOG.warn("{}", line));
    }

    /**
     * Does the work of {@link #rebuild(HolderLookup.Provider)}, and sends each warning to {@code
     * warnings} instead of the log. For tests, which count the warnings.
     */
    public static void rebuild(HolderLookup.Provider registries, Consumer<String> warnings) {
        Objects.requireNonNull(warnings, "warnings");
        Map<EntityType<?>, SpeciesData> species = SpeciesRegistry.records();
        List<HolderSet.Named<EntityType<?>>> tags = cladeTags(registries);
        taggedClades = resolve(tags, species.keySet(), warnings);

        Set<String> known = new HashSet<>(CARD_CLADES);
        tags.forEach(tag -> known.add(cladeName(tag.key())));
        species.values().forEach(data -> data.clade().ifPresent(known::add));
        warnOfUnknownClades(species.values(), known, warnings);
    }

    /**
     * Returns the names in the three prey lists of {@code hunter} that are not in {@code known}.
     *
     * @param hunter a species record
     * @param known the known clade names
     * @return the unknown names, each one time; empty when every name is known
     */
    public static SortedSet<String> unknownClades(SpeciesData hunter, Set<String> known) {
        SpeciesData.Diet lists = hunter.diet();
        SortedSet<String> unknown = new TreeSet<>(lists.preyPreferences().keySet());
        unknown.addAll(lists.avoids());
        unknown.addAll(lists.neverAttacks());
        unknown.removeAll(known);
        return unknown;
    }

    /** The clade tags of a data load, by tag id. */
    private static List<HolderSet.Named<EntityType<?>>> cladeTags(
            HolderLookup.Provider registries) {
        return registries
                .lookupOrThrow(Registries.ENTITY_TYPE)
                .listTags()
                .filter(tag -> isCladeTag(tag.key()))
                .sorted(Comparator.comparing(tag -> tag.key().location()))
                .toList();
    }

    private static boolean isCladeTag(TagKey<EntityType<?>> tag) {
        return tag.location().getNamespace().equals(Constants.MODID)
                && tag.location().getPath().startsWith(TAG_FOLDER);
    }

    private static String cladeName(TagKey<EntityType<?>> tag) {
        return tag.location().getPath().substring(TAG_FOLDER.length());
    }

    /** The clade of each type that is in one clade tag and has no species record. */
    private static Map<EntityType<?>, String> resolve(
            List<HolderSet.Named<EntityType<?>>> tags,
            Set<EntityType<?>> speciesTypes,
            Consumer<String> warnings) {
        // By type id, so the warnings of two loads with the same faults are equal.
        Map<EntityType<?>, List<TagKey<EntityType<?>>>> tagsOfType =
                new TreeMap<>(Comparator.comparing(EntityType::getKey));
        for (HolderSet.Named<EntityType<?>> tag : tags) {
            for (Holder<EntityType<?>> member : tag) {
                tagsOfType.computeIfAbsent(member.value(), _ -> new ArrayList<>()).add(tag.key());
            }
        }

        Map<EntityType<?>, String> clades = new HashMap<>();
        tagsOfType.forEach((type, keys) -> {
            if (speciesTypes.contains(type)) {
                warnings.accept(
                        EntityType.getKey(type)
                                + ": it has a species file, and only that file can give its clade,"
                                + " so these clade tags have no effect on it: "
                                + ids(keys));
            } else if (keys.size() > 1) {
                warnings.accept(
                        EntityType.getKey(type)
                                + ": in more than one clade tag, so it gets no clade: "
                                + ids(keys));
            } else {
                clades.put(type, cladeName(keys.getFirst()));
            }
        });
        return Map.copyOf(clades);
    }

    private static String ids(List<TagKey<EntityType<?>>> tags) {
        return tags.stream()
                .map(tag -> tag.location().toString())
                .collect(Collectors.joining(", "));
    }

    private static void warnOfUnknownClades(
            Collection<SpeciesData> species, Set<String> known, Consumer<String> warnings) {
        species.stream()
                .sorted(Comparator.comparing(SpeciesData::entityType))
                .forEach(data -> {
                    SortedSet<String> unknown = unknownClades(data, known);
                    if (!unknown.isEmpty()) {
                        warnings.accept(
                                data.entityType()
                                        + ": "
                                        + unknown.size()
                                        + " unknown prey clades: "
                                        + String.join(", ", unknown));
                    }
                });
    }
}
