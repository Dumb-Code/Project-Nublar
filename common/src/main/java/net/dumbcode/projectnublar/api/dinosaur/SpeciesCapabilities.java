package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;

/**
 * What a species can do that not every dinosaur can, and the behaviours that need it (BD-33). It is
 * fixed here, in Java: a species file can take a capability away where it has a key for that, as
 * {@code behaviour.cornered_defence}, and it can never add one. The Sorna models are skin sets of
 * their species, so they have no row of their own.
 */
public final class SpeciesCapabilities {
    /** Something that not every species can do. */
    public enum Capability {
        /** It hunts animals. */
        HUNT,
        /** It spits venom. */
        SPIT,
        /** It strikes at whoever corners it. */
        CORNERED_DEFENCE
    }

    /** One with no row here can do nothing special. */
    private static final Map<Identifier, Set<Capability>> BY_SPECIES =
            Map.of(
                    Constants.modLoc("tyrannosaurus_rex"),
                    Set.of(Capability.HUNT),
                    Constants.modLoc("velociraptor"),
                    Set.of(Capability.HUNT),
                    Constants.modLoc("dilophosaurus"),
                    Set.of(Capability.HUNT, Capability.SPIT),
                    Constants.modLoc("gallimimus"),
                    Set.of(Capability.CORNERED_DEFENCE),
                    Constants.modLoc("parasaurolophus"),
                    Set.of(Capability.CORNERED_DEFENCE));

    /**
     * The entries of the ladder that need a capability. A behaviour with no row here needs none, so
     * the brain of every species holds it.
     */
    private static final List<LadderEntry> LADDER =
            List.of(
                    new LadderEntry(DinoActivity.CORE, "SetHunting", Capability.HUNT),
                    new LadderEntry(DinoActivity.HUNT, "SoloHuntingBehaviour", Capability.HUNT),
                    new LadderEntry(DinoActivity.HUNT, "SoloHuntRoamBehaviour", Capability.HUNT));

    private SpeciesCapabilities() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns what a species can do beside what every dinosaur does.
     *
     * @param type the entity type of the species
     * @return its capabilities, unmodifiable; empty for a type with none
     */
    public static Set<Capability> of(EntityType<?> type) {
        return of(EntityType.getKey(type));
    }

    static Set<Capability> of(Identifier species) {
        return BY_SPECIES.getOrDefault(species, Set.of());
    }

    /** Returns the species that have a capability, sorted by id. */
    static List<Identifier> speciesWith(Capability capability) {
        return BY_SPECIES.keySet().stream()
                .filter(species -> of(species).contains(capability))
                .sorted()
                .toList();
    }

    /**
     * Returns whether the brain of a species goes without a behaviour, because the species lacks
     * the capability that the behaviour needs in that rung.
     *
     * @param type the entity type of the species
     * @param rung the rung whose list names the behaviour
     * @param behaviour the simple name of its class
     */
    public static boolean leavesOut(EntityType<?> type, DinoActivity rung, String behaviour) {
        for (LadderEntry entry : LADDER) {
            if (entry.rung() == rung && entry.behaviour().equals(behaviour)) {
                return !of(type).contains(entry.needs());
            }
        }
        return false;
    }

    /**
     * Returns the log lines of a species load about one species: one line for each behaviour that
     * its brain goes without ({@link #leavesOut}).
     *
     * @param type the entity type of the species
     * @return the lines, in the order of the ladder; unmodifiable
     */
    public static List<String> leftOutLines(EntityType<?> type) {
        return leftOutLines(EntityType.getKey(type));
    }

    static List<String> leftOutLines(Identifier species) {
        List<String> lines = new ArrayList<>();
        for (LadderEntry entry : LADDER) {
            if (!of(species).contains(entry.needs())) {
                lines.add(
                        "%s: no %s (needs %s)"
                                .formatted(species.getPath(), entry.behaviour(), entry.needs()));
            }
        }
        return List.copyOf(lines);
    }

    /**
     * One row of the table that both the build of a brain and the log of a species load read.
     *
     * @param rung the rung whose list names the behaviour
     * @param behaviour the simple name of its class
     * @param needs what a species must be able to do to have it
     */
    private record LadderEntry(DinoActivity rung, String behaviour, Capability needs) {}
}
