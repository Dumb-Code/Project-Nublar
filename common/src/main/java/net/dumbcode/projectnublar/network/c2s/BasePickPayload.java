package net.dumbcode.projectnublar.network.c2s;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

/**
 * Client-to-server: the dinosaur that the client picks as the base of Edit data that has none, and
 * for Begin, the press of Begin. The Edit tab sends the base that it shows for such data; the
 * Synthesis tab's Begin sends the dinosaur that the screen shows. Field order on the wire: the
 * BlockPos, the pick (optional entity type), the Begin flag, then the view version as a var-int.
 *
 * <p>The server checks that the sender has this Sequencer's menu open and that the block is a
 * Sequencer. It never takes the pick as it is: the Sequencer resolves the base by its own rule
 * ({@link DefaultBase#of}), where a pick counts only as a dinosaur on the drive with DNA at the
 * clone threshold, and checks the clean genome as an edit. Edit data that has a dinosaur base
 * already stays, so a late pick never replaces a genome that a player's edit stored ({@link
 * SequencerBlockEntity#takeDinosaurBase}).
 *
 * <p>Begin takes ingredients, so it makes only what the player saw: a Begin of another view version
 * is refused, as the drive was swapped or the rules changed, and so is one for another dinosaur
 * than the Sequencer has now ({@link SequencerBlockEntity#checkShown}).
 *
 * @param pos the Sequencer's master position
 * @param picked the picked dinosaur, or empty for none
 * @param begin true for a press of Begin, which starts synthesis after the pick
 * @param viewVersion the version of the view that the screen shows; only Begin reads it
 */
public record BasePickPayload(
        BlockPos pos, Optional<EntityType<?>> picked, boolean begin, int viewVersion)
        implements CustomPacketPayload {
    /** The payload id's path, for the log. */
    private static final String ID = "base_pick";

    /** The payload id, {@code projectnublar:base_pick}. */
    public static final Type<BasePickPayload> TYPE = new Type<>(Constants.modLoc(ID));

    /** The position, the pick, the Begin flag, then the view version. */
    public static final StreamCodec<RegistryFriendlyByteBuf, BasePickPayload> STREAM_CODEC =
            StreamCodec.composite(
                    BlockPos.STREAM_CODEC,
                    BasePickPayload::pos,
                    ByteBufCodecs.optional(EntityType.STREAM_CODEC),
                    BasePickPayload::picked,
                    ByteBufCodecs.BOOL,
                    BasePickPayload::begin,
                    ByteBufCodecs.VAR_INT,
                    BasePickPayload::viewVersion,
                    BasePickPayload::new);

    /**
     * Checks that no component is null.
     *
     * @throws NullPointerException if the position or the pick is null
     */
    public BasePickPayload {
        Objects.requireNonNull(pos, "pos");
        Objects.requireNonNull(picked, "picked");
    }

    @Override
    public Type<BasePickPayload> type() {
        return TYPE;
    }

    /**
     * Applies the pick on the server thread (the loader adapter enqueues it), then Begin when it is
     * one. Does nothing and logs one debug line when the sender has no menu of this Sequencer open
     * or the block is no Sequencer ({@link SequencerPayloadChecks#openSequencer}). A Begin for
     * something else than the Sequencer has now starts nothing and takes nothing, and its reason is
     * logged ({@link #checkBegin}).
     *
     * @param sender the player who sent the payload
     * @param species the server's species records for the edit check
     * @throws NullPointerException if the species lookup is null
     */
    public void handle(ServerPlayer sender, Function<EntityType<?>, SpeciesData> species) {
        Objects.requireNonNull(species, "species");
        SequencerBlockEntity sequencer =
                SequencerPayloadChecks.openSequencer(
                        sender, ID, pos, menu -> pos.equals(menu.pos()));
        if (sequencer == null) {
            return;
        }
        EntityType<?> pick = picked.orElse(null);
        if (begin) {
            EditVerdict verdict = checkBegin(sequencer);
            if (verdict != EditVerdict.OK) {
                SequencerPayloadChecks.logRefusal(ID, sender, sequencer, verdict);
                return;
            }
            // The facts of the base that Begin takes, worked out with no write: a refused Begin
            // leaves an untouched Sequencer untouched.
            BaseSpecies base = BaseSpecies.of(sequencer.dinosaurBase(pick), species);
            sequencer.beginSynthesis(pick, base);
        } else {
            sequencer.takeDinosaurBase(pick);
        }
    }

    /**
     * Whether the screen showed the drive and the dinosaur that Begin would take now. A screen that
     * knows no dinosaur names none, and the view version alone decides.
     */
    private EditVerdict checkBegin(SequencerBlockEntity sequencer) {
        if (viewVersion != sequencer.viewVersion()) {
            return EditVerdict.STALE_VIEW;
        }
        return picked.map(sequencer::checkShown).orElse(EditVerdict.OK);
    }
}
