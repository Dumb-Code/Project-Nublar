package net.dumbcode.projectnublar.network.s2c;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server-to-client: the server's check refused the edit packet of the player's open Sequencer menu,
 * and why (F1.5 Task 20). The server sends it to the player who sent the packet, after it logs the
 * refusal; the Edit tab shows the reason, and a colour try that Apply sent stays. Wire format: the
 * menu id as a var-int, then the verdict by its place in {@link EditVerdict}. Server and client run
 * the same mod version, so the places match. Immutable.
 *
 * @param containerId the id of the menu whose packet was refused
 * @param verdict why; never {@link EditVerdict#OK}
 */
public record EditRefusalPayload(int containerId, EditVerdict verdict)
        implements CustomPacketPayload {
    /** The payload id, {@code projectnublar:edit_refusal}. */
    public static final Type<EditRefusalPayload> TYPE =
            new Type<>(Constants.modLoc("edit_refusal"));

    private static final List<EditVerdict> VERDICTS = List.of(EditVerdict.values());

    /** A verdict by its place; an unknown place fails the decode. */
    private static final StreamCodec<ByteBuf, EditVerdict> VERDICT_CODEC =
            ByteBufCodecs.VAR_INT.map(EditRefusalPayload::verdictAt, EditVerdict::ordinal);

    /** The menu id, then the verdict. */
    public static final StreamCodec<RegistryFriendlyByteBuf, EditRefusalPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    EditRefusalPayload::containerId,
                    VERDICT_CODEC,
                    EditRefusalPayload::verdict,
                    EditRefusalPayload::new);

    /**
     * Checks the verdict.
     *
     * @throws NullPointerException if the verdict is null
     * @throws IllegalArgumentException if the verdict is {@link EditVerdict#OK}
     */
    public EditRefusalPayload {
        Objects.requireNonNull(verdict, "verdict");
        if (verdict == EditVerdict.OK) {
            throw new IllegalArgumentException("A refusal needs a reason, not OK");
        }
    }

    private static EditVerdict verdictAt(int place) {
        if (place <= 0 || place >= VERDICTS.size()) {
            throw new DecoderException("No refusal verdict at place " + place);
        }
        return VERDICTS.get(place);
    }

    @Override
    public Type<EditRefusalPayload> type() {
        return TYPE;
    }
}
