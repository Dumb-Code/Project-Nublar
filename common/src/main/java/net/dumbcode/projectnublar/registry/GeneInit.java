package net.dumbcode.projectnublar.registry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.DeferredSupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.IdRedirects;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Defines the custom {@code projectnublar:gene} registry and registers every gene.
 *
 * <p>The registry key and the gene id strings are frozen contracts; a renamed gene gets a line in
 * {@link IdRedirects}. The order of the list is free: only the compressed form of {@link
 * #byNameCodec} uses the raw ids, on the wire within one session, never in a save.
 */
public class GeneInit {

    public static ResourceKey<Registry<Genes.Gene>> GENE_KEY =
            ResourceKey.createRegistryKey(Constants.modLoc("gene"));
    public static DeferredRegister<Genes.Gene> GENES = DeferredRegister.create(Constants.MODID, GENE_KEY);
    /** The genes of the fields below, in register order; only their initialisers add to it. */
    private static final List<Genes.Gene> definedGenes = new ArrayList<>();
    private static final List<Genes.Gene> DEFINED_VIEW = Collections.unmodifiableList(definedGenes);

    public static final DeferredSupplier<Genes.Gene> AGGRESSION =
            register("aggression", GeneGroup.BEHAVIOUR);
    public static final DeferredSupplier<Genes.Gene> DEFENSE = register("defense", GeneGroup.CORE);
    public static final DeferredSupplier<Genes.Gene> EAT_RATE =
            register("eat_rate", GeneGroup.NEEDS);
    public static final DeferredSupplier<Genes.Gene> HEALTH = register("health", GeneGroup.CORE);
    public static final DeferredSupplier<Genes.Gene> HEALTH_REGEN =
            register("health_regen", GeneGroup.CORE);
    public static final DeferredSupplier<Genes.Gene> HEAT_RESISTANCE =
            register("heat_resistance", GeneGroup.BREEDING_SURVIVAL);
    /** The size of the group that the animal starts: a herd, or the pack of a carnivore (D889). */
    public static final DeferredSupplier<Genes.Gene> SOCIAL =
            register("social", GeneGroup.BEHAVIOUR);
    public static final DeferredSupplier<Genes.Gene> IMMUNITY =
            register("immunity", GeneGroup.BREEDING_SURVIVAL);
    public static final DeferredSupplier<Genes.Gene> INTELLIGENCE =
            register("intelligence", GeneGroup.BEHAVIOUR);
    public static final DeferredSupplier<Genes.Gene> JUMP =
            register("jump", GeneGroup.BREEDING_SURVIVAL);
    public static final DeferredSupplier<Genes.Gene> NOCTURNAL =
            register("nocturnal", GeneGroup.BEHAVIOUR);
    /** The breeding chance; the eggs per clutch land with F2.5 (D889). */
    public static final DeferredSupplier<Genes.Gene> FERTILITY =
            register("fertility", GeneGroup.BREEDING_SURVIVAL);
    public static final DeferredSupplier<Genes.Gene> SIZE = register("size", GeneGroup.CORE);
    public static final DeferredSupplier<Genes.Gene> SPEED = register("speed", GeneGroup.CORE);
    public static final DeferredSupplier<Genes.Gene> STOMACH_CAPACITY =
            register("stomach_capacity", GeneGroup.NEEDS);
    public static final DeferredSupplier<Genes.Gene> STRENGTH =
            register("strength", GeneGroup.CORE);
    public static final DeferredSupplier<Genes.Gene> TAMABILITY =
            register("tamability", GeneGroup.BEHAVIOUR);
    public static final DeferredSupplier<Genes.Gene> UNDERWATER_CAPACITY =
            register("underwater_capacity", GeneGroup.BREEDING_SURVIVAL);
    public static final DeferredSupplier<Genes.Gene> COLOR =
            register("color", GeneGroup.LOOK, GeneKind.COLOUR);
    public static final DeferredSupplier<Genes.Gene> GENDER =
            register("gender", GeneGroup.LOOK, GeneKind.GENDER);
    public static final DeferredSupplier<Genes.Gene> THIRST = register("thirst", GeneGroup.NEEDS);
    public static final DeferredSupplier<Genes.Gene> ENERGY = register("energy", GeneGroup.NEEDS);
    public static final DeferredSupplier<Genes.Gene> GESTATION_TIME =
            register("gestation_time", GeneGroup.BREEDING_SURVIVAL);
    public static final DeferredSupplier<Genes.Gene> STRESS_TOLERANCE =
            register("stress_tolerance", GeneGroup.BEHAVIOUR);
    /** How fast the animal turns (D757); its turn-rate effect lands with F2.0 and F2.1. */
    public static final DeferredSupplier<Genes.Gene> AGILITY = register("agility", GeneGroup.CORE);

    /** Registers a number gene. */
    private static DeferredSupplier<Genes.Gene> register(String name, GeneGroup group) {
        return register(name, group, GeneKind.NUMBER);
    }

    /** Registers a gene; the registry holds the same object that {@link #getList} lists. */
    private static DeferredSupplier<Genes.Gene> register(
            String name, GeneGroup group, GeneKind kind) {
        Genes.Gene gene = new Genes.Gene(name, group, kind);
        definedGenes.add(gene);
        return GENES.register(name, () -> gene);
    }

    public static void loadClass() {
        GENES.register();
    }

    /**
     * Returns every gene of the mod in register order: the objects that the registry holds. It
     * needs no built registry, so a unit test can read it too. Immutable.
     */
    public static List<Genes.Gene> getList() {
        return DEFINED_VIEW;
    }

    /** Codec resolving genes by registry name, with a compressed raw-id alternative. */
    public static Codec<Genes.Gene> byNameCodec() {
        Codec<Genes.Gene> nameCodec = Identifier.CODEC.flatXmap(
                location -> Optional.ofNullable(GENES.getRegistrar().get(location))
                        .map(DataResult::success)
                        .orElseGet(() -> DataResult.error(
                                () -> "Unknown registry key in " + GENE_KEY + ": " + location)),
                gene -> GENES.getRegistrar().getKey(gene)
                        .map(ResourceKey::identifier)
                        .map(DataResult::success)
                        .orElseGet(() -> DataResult.error(
                                () -> "Unknown registry element in " + GENE_KEY + ":" + gene)));
        Codec<Genes.Gene> idCodec = ExtraCodecs.idResolverCodec(
                gene -> GENES.getRegistrar().getKey(gene).isPresent()
                        ? GENES.getRegistrar().getRawId(gene)
                        : -1,
                value -> GENES.getRegistrar().byRawId(value),
                -1);
        return ExtraCodecs.orCompressed(nameCodec, idCodec);
    }

    /**
     * Codec of the gene values of a {@code gene_data} file: gene id to value, in the order of the
     * file. The read passes each name through {@link IdRedirects#gene}, so a file with an old name
     * loads, and {@link IdRedirects#putMerged} joins two old names of one gene. A gene that the
     * mod does not have fails the read. The read needs no built registry.
     */
    public static Codec<Map<Genes.Gene, Double>> geneValuesCodec() {
        return Codec.of(
                Codec.unboundedMap(byNameCodec(), Codec.DOUBLE),
                Codec.unboundedMap(Identifier.CODEC, Codec.DOUBLE).flatMap(GeneInit::byGene));
    }

    private static DataResult<Map<Genes.Gene, Double>> byGene(Map<Identifier, Double> saved) {
        Map<Genes.Gene, Double> genes = LinkedHashMap.newLinkedHashMap(saved.size());
        for (Map.Entry<Identifier, Double> entry : saved.entrySet()) {
            Identifier id = entry.getKey();
            Genes.Gene gene = id.getNamespace().equals(Constants.MODID)
                    ? Genes.byName(IdRedirects.gene(id.getPath()))
                    : null;
            if (gene == null) {
                return DataResult.error(() -> "Unknown registry key in " + GENE_KEY + ": " + id);
            }
            IdRedirects.putMerged(genes, gene, entry.getValue());
        }
        return DataResult.success(genes);
    }
}
