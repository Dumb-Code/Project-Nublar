package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.util.InclusiveRange;
import org.jetbrains.annotations.Nullable;

/**
 * Skin sets that no species file has, for the client alone. The client gets another projection of a
 * species, as after a {@code /reload} of the server; the server keeps its record, so there an
 * animal of such a set is one of the base set.
 */
final class TestSpecies {
    /** An animal that stands does no act. The calm time, in ticks, then says nothing (a guess). */
    private static final IdleHabits NO_ACTS = onlyActs(new InclusiveRange<>(200, 400), Set.of());

    private TestSpecies() {
        throw new AssertionError("No instances");
    }

    /**
     * Gives each animal that stands the same pose in each run, on this client until it leaves the
     * world: it plays its main idle clip only, with the head up.
     */
    static void keepMainIdle(ClientGameTestContext context) {
        context.waitFor(client -> !SpeciesRegistry.projections().isEmpty());
        context.runOnClient(client ->
                SpeciesRegistry.acceptProjections(
                        SpeciesRegistry.projections().values().stream()
                                .map(species -> withIdle(species, NO_ACTS))
                                .toList()));
    }

    /**
     * Returns the habits of an animal that does only some acts while it stands.
     *
     * @param calmTicks how long it is calm between two of them
     * @param acts the names of their clips
     */
    static IdleHabits onlyActs(InclusiveRange<Integer> calmTicks, Set<String> acts) {
        return new IdleHabits(
                calmTicks,
                IntStream.range(0, AnimationChoice.IDLE.size())
                        .mapToObj(AnimationChoice.IDLE::name)
                        .filter(name -> !acts.contains(name))
                        .collect(Collectors.toMap(name -> name, _ -> 0)));
    }

    /**
     * Gives the client another projection of one species, until the restore.
     *
     * @param change makes the new projection from the present one
     */
    static Restore change(
            ClientGameTestContext context, Body body, UnaryOperator<SpeciesProjection> change) {
        List<SpeciesProjection> before =
                context.computeOnClient(
                        client -> List.copyOf(SpeciesRegistry.projections().values()));
        context.runOnClient(client -> {
            SpeciesProjection old = SpeciesRegistry.projections().get(body.type());
            require(old != null, "The server sent no " + body);
            List<SpeciesProjection> now = new ArrayList<>(before);
            require(now.remove(old), "The client has no projection of " + body);
            now.add(change.apply(old));
            SpeciesRegistry.acceptProjections(now);
        });
        return () -> context.runOnClient(client -> SpeciesRegistry.acceptProjections(before));
    }

    /** Returns a projection with one more skin set, in place of the one that has its id. */
    static SpeciesProjection withSet(SpeciesProjection species, SkinSet set) {
        List<SkinData.Entry> sets = new ArrayList<>(species.skins().sets());
        sets.removeIf(entry -> entry.set().id().equals(set.id()));
        sets.add(new SkinData.Entry(set));
        return withSkins(species, new SkinData(sets, species.skins().eyeshine()));
    }

    /** Returns a projection whose eyes shine in another colour. */
    static SpeciesProjection withEyeshine(SpeciesProjection species, int colour) {
        double pupil = species.skins().eyeshine().orElseThrow().pupil();
        return withSkins(
                species,
                new SkinData(
                        species.skins().sets(),
                        Optional.of(new SpeciesData.Eyeshine(colour, pupil))));
    }

    private static SpeciesProjection withSkins(SpeciesProjection species, SkinData skins) {
        return with(species, skins, species.idle());
    }

    /** Returns a projection whose standing animals act in another way. */
    static SpeciesProjection withIdle(SpeciesProjection species, IdleHabits idle) {
        return with(species, species.skins(), idle);
    }

    private static SpeciesProjection with(
            SpeciesProjection species, SkinData skins, IdleHabits idle) {
        return new SpeciesProjection(
                species.entityType(),
                species.baseHeightBlocks(),
                species.period(),
                species.layers(),
                species.eggModel(),
                species.eggTint(),
                species.labHatchSuccess(),
                species.growthDays(),
                species.turnRateDegPerTick(),
                species.hatchlingTurnRateDegPerTick(),
                species.adultMassKg(),
                species.eggScale(),
                skins,
                species.genderSizeWeights(),
                idle);
    }

    /**
     * Makes a skin set with the numbers of the base set.
     *
     * @param textureSet its texture folder; empty for the files of the base set
     * @param model its own model, or null for that of the species
     * @param heightFactor its height against the one of the base set
     */
    static SkinSet set(
            SpeciesProjection species,
            String id,
            String textureSet,
            @Nullable SkinModel model,
            double heightFactor) {
        SkinNumbers base = species.skins().sets().getFirst().set().numbers();
        SkinNumbers numbers =
                new SkinNumbers(
                        base.adultHeightBlocks() * heightFactor,
                        base.walkSpeed(),
                        base.runSpeed(),
                        base.ambleSpeed(),
                        base.turnRateDegrees(),
                        base.hatchlingTurnRateDegrees(),
                        base.gait(),
                        base.gaitByModel());
        return new SkinSet(
                id,
                textureSet,
                List.of(),
                Optional.ofNullable(model),
                numbers,
                SkinSet.FULL_COLOUR_STRENGTH);
    }

    /** Returns a genome with a picked skin set. */
    static DinoData ofSet(DinoData genome, String id) {
        return ofSet(genome, id, null);
    }

    /**
     * Returns a genome with a picked skin set and picked layers.
     *
     * @param layers the layers, or null for those of the set
     */
    static DinoData ofSet(DinoData genome, String id, @Nullable LayerPicks layers) {
        LookChoices look = genome.lookChoices();
        return genome.withLookChoices(
                look.withPhenotype(
                        new Phenotype(
                                Optional.of(id), Optional.empty(), Optional.ofNullable(layers))));
    }
}
