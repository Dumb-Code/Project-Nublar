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
 * Server-to-client: the server's answer to one packet of the Edit tab of the player's open
 * Sequencer menu, the edit packet or "Save preset" (F1.5b Task 16, D927). The server sends it to
 * the player who sent the packet, and to no other, for every request that reaches its Sequencer:
 * {@link EditVerdict#OK} for an accepted one, else the reason. It carries the number that the
 * client gave the request, so the Edit tab ends the wait of that very Apply or save. Wire format:
 * the menu id as a var-int, the request by its own id ({@link Request#id}), the number as a
 * var-int, the verdict by its name, then the detail; never by a place in an enum. Immutable.
 *
 * @param containerId the id of the menu whose packet was answered
 * @param request which packet was answered
 * @param number the client's number of the request
 * @param verdict {@link EditVerdict#OK}, or why the server refused the request
 * @param detail a short text for the reason, at most {@link #MAX_DETAIL_LENGTH} characters; empty
 *     for none
 */
public record EditAnswerPayload(
        int containerId, Request request, int number, EditVerdict verdict, String detail)
        implements CustomPacketPayload {
    /** The payload id, {@code projectnublar:edit_answer}. */
    public static final Type<EditAnswerPayload> TYPE = new Type<>(Constants.modLoc("edit_answer"));

    /** The longest detail on the wire, in characters. */
    public static final int MAX_DETAIL_LENGTH = 64;

    /** The longest verdict name on the wire; the names are far shorter. */
    private static final int MAX_NAME_LENGTH = 64;

    /** A verdict by its name; an unknown name fails the decode. */
    private static final StreamCodec<ByteBuf, EditVerdict> VERDICT_CODEC =
            ByteBufCodecs.stringUtf8(MAX_NAME_LENGTH)
                    .map(EditAnswerPayload::verdictNamed, EditVerdict::name);

    /** The menu id, the request, the number, the verdict, then the detail. */
    public static final StreamCodec<RegistryFriendlyByteBuf, EditAnswerPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    EditAnswerPayload::containerId,
                    Request.STREAM_CODEC,
                    EditAnswerPayload::request,
                    ByteBufCodecs.VAR_INT,
                    EditAnswerPayload::number,
                    VERDICT_CODEC,
                    EditAnswerPayload::verdict,
                    ByteBufCodecs.stringUtf8(MAX_DETAIL_LENGTH),
                    EditAnswerPayload::detail,
                    EditAnswerPayload::new);

    /**
     * Checks the request, the verdict and the detail.
     *
     * @throws NullPointerException if the request, the verdict or the detail is null
     * @throws IllegalArgumentException if the detail is longer than {@link #MAX_DETAIL_LENGTH}
     */
    public EditAnswerPayload {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(verdict, "verdict");
        Objects.requireNonNull(detail, "detail");
        if (detail.length() > MAX_DETAIL_LENGTH) {
            throw new IllegalArgumentException(
                    "A detail has at most " + MAX_DETAIL_LENGTH + " characters: " + detail);
        }
    }

    private static EditVerdict verdictNamed(String name) {
        for (EditVerdict verdict : EditVerdict.values()) {
            if (verdict.name().equals(name)) {
                return verdict;
            }
        }
        throw new DecoderException("No verdict named " + name);
    }

    @Override
    public Type<EditAnswerPayload> type() {
        return TYPE;
    }

    /** The packet of the Edit tab that the server answered. */
    public enum Request {
        /** The edit packet, which Apply and each control send ({@code UpdateEditInfoPacket}). */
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
            throw new DecoderException("No answered request with id " + id);
        }
    }
}
