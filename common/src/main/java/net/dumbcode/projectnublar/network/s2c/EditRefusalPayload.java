package net.dumbcode.projectnublar.network.s2c;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server-to-client: the server's check refused a packet of the Edit tab of the player's open
 * Sequencer menu, the edit packet or "Save preset", and why (F1.5 Task 20). The server sends it to
 * the player who sent the packet, after it logs the refusal; the Edit tab shows the reason and ends
 * the wait of its Apply or its save. Wire format: the menu id as a var-int, the request by its own
 * id ({@link Request#id}), then the verdict by its name; never by a place in an enum. Immutable.
 *
 * @param containerId the id of the menu whose packet was refused
 * @param request which packet was refused
 * @param verdict why; never {@link EditVerdict#OK}
 */
public record EditRefusalPayload(int containerId, Request request, EditVerdict verdict)
        implements CustomPacketPayload {
    /** The payload id, {@code projectnublar:edit_refusal}. */
    public static final Type<EditRefusalPayload> TYPE =
            new Type<>(Constants.modLoc("edit_refusal"));

    /** The longest verdict name on the wire; the names are far shorter. */
    private static final int MAX_NAME_LENGTH = 64;

    /** A verdict by its name; an unknown name or OK fails the decode. */
    private static final StreamCodec<ByteBuf, EditVerdict> VERDICT_CODEC =
            ByteBufCodecs.stringUtf8(MAX_NAME_LENGTH)
                    .map(EditRefusalPayload::verdictNamed, EditVerdict::name);

    /** The menu id, the request, then the verdict. */
    public static final StreamCodec<RegistryFriendlyByteBuf, EditRefusalPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    EditRefusalPayload::containerId,
                    Request.STREAM_CODEC,
                    EditRefusalPayload::request,
                    VERDICT_CODEC,
                    EditRefusalPayload::verdict,
                    EditRefusalPayload::new);

    /**
     * Checks the request and the verdict.
     *
     * @throws NullPointerException if the request or the verdict is null
     * @throws IllegalArgumentException if the verdict is {@link EditVerdict#OK}
     */
    public EditRefusalPayload {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(verdict, "verdict");
        if (verdict == EditVerdict.OK) {
            throw new IllegalArgumentException("A refusal needs a reason, not OK");
        }
    }

    private static EditVerdict verdictNamed(String name) {
        for (EditVerdict verdict : EditVerdict.values()) {
            if (verdict != EditVerdict.OK && verdict.name().equals(name)) {
                return verdict;
            }
        }
        throw new DecoderException("No refusal verdict named " + name);
    }

    @Override
    public Type<EditRefusalPayload> type() {
        return TYPE;
    }

    /** The packet of the Edit tab that the server refused. */
    public enum Request {
        /** The edit packet, which Apply sends ({@code UpdateEditInfoPacket}). */
        EDIT(0),
        /** "Save preset" ({@code SaveColourPresetPacket}). */
        PRESET(1);

        /** The request on the wire, by its own id, never by its place in the enum. */
        public static final StreamCodec<ByteBuf, Request> STREAM_CODEC =
                ByteBufCodecs.VAR_INT.map(Request::byId, Request::id);

        private final int id;

        Request(int id) {
            this.id = id;
        }

        /** Returns the request's id on the wire. */
        public int id() {
            return this.id;
        }

        private static Request byId(int id) {
            for (Request request : values()) {
                if (request.id == id) {
                    return request;
                }
            }
            throw new DecoderException("No refused request with id " + id);
        }
    }
}
