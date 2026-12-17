package net.dumbcode.projectnublar.network.s2c;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link EditAnswerPayload}, the server's answer to an edit packet or a save (F1.5b Task 16), and
 * {@link EditViewPayload}, the Edit tab's view: each reads back as written; the answer's wire holds
 * the request's own id, the number and the verdict's name, never a place in an enum; an unknown
 * name or id fails, and so does a detail of more than 64 characters.
 */
class EditAnswerPayloadTest {
    private static final int MENU_ID = 7;
    private static final int NUMBER = 42;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void eachAnswerRoundTripsWithOkAndWithARefusal() {
        for (EditAnswerPayload.Request request : EditAnswerPayload.Request.values()) {
            for (EditVerdict verdict : EditVerdict.values()) {
                assertRoundTrip(new EditAnswerPayload(MENU_ID, request, NUMBER, verdict, ""));
            }
        }
        assertRoundTrip(
                new EditAnswerPayload(
                        MENU_ID,
                        EditAnswerPayload.Request.EDIT,
                        NUMBER,
                        EditVerdict.COLOUR_LOCKED,
                        "x".repeat(EditAnswerPayload.MAX_DETAIL_LENGTH)));
    }

    @Test
    void theWireHoldsTheRequestIdTheNumberAndTheVerdictName() {
        RegistryFriendlyByteBuf buf = newBuffer();
        EditAnswerPayload.STREAM_CODEC.encode(
                buf,
                new EditAnswerPayload(
                        MENU_ID, EditAnswerPayload.Request.PRESET, NUMBER, EditVerdict.OK, "base"));

        assertEquals(MENU_ID, buf.readVarInt());
        assertEquals(1, buf.readVarInt());
        assertEquals(NUMBER, buf.readVarInt());
        assertEquals("OK", buf.readUtf());
        assertEquals("base", buf.readUtf());
        assertFalse(buf.isReadable());
        assertEquals(0, EditAnswerPayload.Request.EDIT.id());
    }

    @Test
    void anUnknownVerdictOrRequestIsRefused() {
        assertThrows(DecoderException.class, () -> decode(0, "NO_SUCH_VERDICT", ""));
        assertThrows(DecoderException.class, () -> decode(2, "NO_DRIVE", ""));
        assertEquals(EditVerdict.NO_DRIVE, decode(0, "NO_DRIVE", "").verdict());
        assertEquals(EditVerdict.OK, decode(1, "OK", "").verdict());
    }

    @Test
    void aDetailOf65CharactersFailsTheDecode() {
        String tooLong = "x".repeat(EditAnswerPayload.MAX_DETAIL_LENGTH + 1);

        assertThrows(DecoderException.class, () -> decode(0, "STALE_VIEW", tooLong));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new EditAnswerPayload(
                                MENU_ID,
                                EditAnswerPayload.Request.EDIT,
                                NUMBER,
                                EditVerdict.STALE_VIEW,
                                tooLong));
        assertEquals(64, EditAnswerPayload.MAX_DETAIL_LENGTH);
    }

    @Test
    void theViewRoundTrips() {
        for (int version : new int[] {0, 1, 300, Integer.MAX_VALUE}) {
            EditViewPayload view = new EditViewPayload(MENU_ID, version);
            RegistryFriendlyByteBuf buf = newBuffer();
            EditViewPayload.STREAM_CODEC.encode(buf, view);
            assertEquals(view, EditViewPayload.STREAM_CODEC.decode(buf));
            assertFalse(buf.isReadable());
        }
    }

    private static void assertRoundTrip(EditAnswerPayload answer) {
        RegistryFriendlyByteBuf buf = newBuffer();
        EditAnswerPayload.STREAM_CODEC.encode(buf, answer);
        assertEquals(answer, EditAnswerPayload.STREAM_CODEC.decode(buf));
        assertFalse(buf.isReadable());
    }

    /** The bytes of an answer of the menu {@link #MENU_ID} and {@link #NUMBER}, written by hand. */
    private static EditAnswerPayload decode(int request, String verdict, String detail) {
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeVarInt(MENU_ID);
        buf.writeVarInt(request);
        buf.writeVarInt(NUMBER);
        buf.writeUtf(verdict);
        buf.writeUtf(detail);
        return EditAnswerPayload.STREAM_CODEC.decode(buf);
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return RegistryFriendlyByteBuf.decorator(RegistryAccess.EMPTY)
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
    }
}
