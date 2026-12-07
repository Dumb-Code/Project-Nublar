package net.dumbcode.projectnublar.network.s2c;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.EntityType;

/**
 * Server-to-client: the gene data of every animal of the server's current data pack load. The
 * server sends it to a player who joins and to every player after {@code /reload}; the client
 * replaces its whole gene table with it. Wire format: the animal count as a var-int, then each
 * animal's entity type and its {@link Animal}.
 *
 * <p>Immutable. The codec refuses a count above its most before it reads or allocates an entry. It
 * holds no class of the gene package, because that would close a package cycle: {@code
 * GeneDataReloadListener} turns the gene data into a payload and back.
 *
 * @param animals the gene data by animal; at most {@link #MAX_ANIMALS}
 */
public record GeneDataSyncPayload(Map<EntityType<?>, Animal> animals)
        implements CustomPacketPayload {

    /** The most animals that one payload carries. */
    public static final int MAX_ANIMALS = 512;

    /** The most genes of an animal, coats of an animal and colours of a coat. */
    public static final int MAX_PARTS = 256;

    /** The payload id, {@code projectnublar:gene_data_sync}. */
    public static final Type<GeneDataSyncPayload> TYPE =
            new Type<>(Constants.modLoc("gene_data_sync"));

    /** The bounded map of animals. */
    public static final StreamCodec<RegistryFriendlyByteBuf, GeneDataSyncPayload> STREAM_CODEC =
            ByteBufCodecs
                    .<RegistryFriendlyByteBuf, EntityType<?>, Animal, Map<EntityType<?>, Animal>>
                            map(
                                    HashMap::newHashMap,
                                    EntityType.STREAM_CODEC,
                                    Animal.STREAM_CODEC,
                                    MAX_ANIMALS)
                    .map(GeneDataSyncPayload::new, GeneDataSyncPayload::animals);

    /**
     * Keeps an immutable copy of the animals.
     *
     * @throws NullPointerException if {@code animals}, one of its keys or one of its values is null
     */
    public GeneDataSyncPayload {
        animals = Map.copyOf(animals);
    }

    @Override
    public Type<GeneDataSyncPayload> type() {
        return TYPE;
    }

    /**
     * The gene data of one animal. Both maps keep their order: the first coat gives the animal its
     * colour on the Sequencer screen. Immutable.
     *
     * @param genes the value of each gene that the animal gives, by the gene's name; at most {@link
     *     #MAX_PARTS}
     * @param colours the colours of each coat, by the coat's name; at most {@link #MAX_PARTS} coats
     *     with as many colours each
     */
    public record Animal(Map<String, Double> genes, Map<String, List<Integer>> colours) {

        /** The two bounded maps. */
        public static final StreamCodec<ByteBuf, Animal> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.<ByteBuf, String, Double, Map<String, Double>>map(
                                LinkedHashMap::newLinkedHashMap,
                                ByteBufCodecs.STRING_UTF8,
                                ByteBufCodecs.DOUBLE,
                                MAX_PARTS),
                        Animal::genes,
                        ByteBufCodecs
                                .<ByteBuf, String, List<Integer>, Map<String, List<Integer>>>map(
                                        LinkedHashMap::newLinkedHashMap,
                                        ByteBufCodecs.STRING_UTF8,
                                        ByteBufCodecs.INT.apply(ByteBufCodecs.list(MAX_PARTS)),
                                        MAX_PARTS),
                        Animal::colours,
                        Animal::new);

        /**
         * Keeps immutable copies of the maps and the lists, in their order.
         *
         * @throws NullPointerException if a map, or a key or value in one, is null
         */
        public Animal {
            genes = ImmutableMap.copyOf(genes);
            colours = ImmutableMap.copyOf(Maps.transformValues(colours, List::copyOf));
        }
    }
}
