package net.dumbcode.projectnublar.network.s2c;

import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server-to-client: the Edit tab's view of the Sequencer for the player of one open menu (F1.5b
 * Task 16, D927). The menu sends it when it opens, and when the Sequencer's view version or its
 * stored genome changes; the handler of a stale edit sends it again. The screen keeps the last one
 * of its menu and sends its version back with each edit and each "Save preset", so the server
 * refuses one made on older data. It also holds what only the server knows of the layer colours
 * (Task 21): the hidden ones, a pair that is too close, and the links of the species. And it holds
 * the species' named variants, which no species sync sends; the skin sets come with the species
 * sync ({@code SpeciesProjection#skins}), so the page and the server read one list. Immutable.
 *
 * <p>Wire format: the menu id and the view version as var-ints, the hidden colours, the close pair,
 * the links, then the named variants. A map of more than {@link DinoData#MAX_LAYER_COLOURS} layers
 * or more than {@link NamedVariant#MAX_PER_SPECIES} named variants fails the decode before the map
 * or the list is made.
 *
 * @param containerId the id of the menu that the view is for
 * @param viewVersion the Sequencer's view version ({@code SequencerBlockEntity#viewVersion})
 * @param hidden the hidden colours of the stored genome's layers (D799)
 * @param tooClose the first pair of coloured layers of the stored genome that look alike, so that
 *     the next clone shifts one of them (D796); empty for none
 * @param leadOfFollower the lead of each linked follower of the stored genome's species: the player
 *     cannot edit a follower alone (D796)
 * @param namedVariants the named variants of the stored genome's species (D800), with their genes
 *     as the animal gets them
 */
public record EditViewPayload(
        int containerId,
        int viewVersion,
        HiddenColours hidden,
        Optional<ClosePair> tooClose,
        Map<VariantLayer, VariantLayer> leadOfFollower,
        List<NamedVariant> namedVariants)
        implements CustomPacketPayload {
    /** The payload id, {@code projectnublar:edit_view}. */
    public static final Type<EditViewPayload> TYPE = new Type<>(Constants.modLoc("edit_view"));

    /** A layer in its saved form; an id that is empty or too long fails the decode. */
    private static final StreamCodec<ByteBuf, VariantLayer> LAYER_CODEC =
            ByteBufCodecs.fromCodec(VariantLayer.CODEC);

    private static final StreamCodec<ByteBuf, Map<VariantLayer, Integer>> HIDDEN_CODEC =
            ByteBufCodecs.map(
                    HashMap::new, LAYER_CODEC, ByteBufCodecs.VAR_INT, DinoData.MAX_LAYER_COLOURS);

    private static final StreamCodec<ByteBuf, Map<VariantLayer, VariantLayer>> LINKS_CODEC =
            ByteBufCodecs.map(HashMap::new, LAYER_CODEC, LAYER_CODEC, DinoData.MAX_LAYER_COLOURS);

    private static final StreamCodec<ByteBuf, ClosePair> PAIR_CODEC =
            StreamCodec.composite(
                    LAYER_CODEC, ClosePair::first, LAYER_CODEC, ClosePair::second, ClosePair::new);

    /** The components in their order. */
    public static final StreamCodec<RegistryFriendlyByteBuf, EditViewPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    EditViewPayload::containerId,
                    ByteBufCodecs.VAR_INT,
                    EditViewPayload::viewVersion,
                    HIDDEN_CODEC.map(HiddenColours::new, HiddenColours::byLayer),
                    EditViewPayload::hidden,
                    ByteBufCodecs.optional(PAIR_CODEC),
                    EditViewPayload::tooClose,
                    LINKS_CODEC,
                    EditViewPayload::leadOfFollower,
                    NamedVariant.STREAM_CODEC.apply(
                            ByteBufCodecs.list(NamedVariant.MAX_PER_SPECIES)),
                    EditViewPayload::namedVariants,
                    EditViewPayload::new);

    /**
     * Checks the components and copies the links and the named variants.
     *
     * @throws NullPointerException if a component, a key, a value or an entry is null
     */
    public EditViewPayload {
        Objects.requireNonNull(hidden, "hidden");
        Objects.requireNonNull(tooClose, "tooClose");
        leadOfFollower = Map.copyOf(leadOfFollower);
        namedVariants = List.copyOf(namedVariants);
    }

    /**
     * Makes a view of a species with no named variant.
     *
     * @param containerId the id of the menu that the view is for
     * @param viewVersion the Sequencer's view version
     * @param hidden the hidden colours of the stored genome's layers
     * @param tooClose the first pair of coloured layers that look alike; empty for none
     * @param leadOfFollower the lead of each linked follower
     * @throws NullPointerException if a component, a key or a value is null
     */
    public EditViewPayload(
            int containerId,
            int viewVersion,
            HiddenColours hidden,
            Optional<ClosePair> tooClose,
            Map<VariantLayer, VariantLayer> leadOfFollower) {
        this(containerId, viewVersion, hidden, tooClose, leadOfFollower, List.of());
    }

    /**
     * Makes a view with no hidden colour, close pair, link or named variant.
     *
     * @param containerId the id of the menu that the view is for
     * @param viewVersion the Sequencer's view version
     */
    public EditViewPayload(int containerId, int viewVersion) {
        this(containerId, viewVersion, HiddenColours.NONE, Optional.empty(), Map.of());
    }

    @Override
    public Type<EditViewPayload> type() {
        return TYPE;
    }

    /**
     * Two layers whose colours look alike on the animal.
     *
     * @param first the layer that comes first in the species' roll order
     * @param second the other layer
     */
    public record ClosePair(VariantLayer first, VariantLayer second) {
        /**
         * Checks the layers.
         *
         * @throws NullPointerException if a layer is null
         */
        public ClosePair {
            Objects.requireNonNull(first, "first");
            Objects.requireNonNull(second, "second");
        }
    }
}
