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
 * {@link EditRefusalPayload}, the server's refusal of an edit packet or a save (F1.5 Task 20): each
 * request and each verdict but OK reads back as written; the wire holds the request's own id and
 * the verdict's name, never a place in an enum; OK, an unknown name or an unknown id fails.
 */
class EditRefusalPayloadTest {
    private static final int MENU_ID = 7;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void eachRefusalRoundTrips() {
        for (EditRefusalPayload.Request request : EditRefusalPayload.Request.values()) {
            for (EditVerdict verdict : EditVerdict.values()) {
                if (verdict != EditVerdict.OK) {
                    EditRefusalPayload refusal = new EditRefusalPayload(MENU_ID, request, verdict);
                    RegistryFriendlyByteBuf buf = newBuffer();
                    EditRefusalPayload.STREAM_CODEC.encode(buf, refusal);
                    assertEquals(refusal, EditRefusalPayload.STREAM_CODEC.decode(buf));
                    assertFalse(buf.isReadable());
                }
            }
        }
    }

    @Test
    void theWireHoldsTheRequestIdAndTheVerdictName() {
        RegistryFriendlyByteBuf buf = newBuffer();
        EditRefusalPayload.STREAM_CODEC.encode(
                buf,
                new EditRefusalPayload(
                        MENU_ID, EditRefusalPayload.Request.PRESET, EditVerdict.COLOUR_LOCKED));

        assertEquals(MENU_ID, buf.readVarInt());
        assertEquals(1, buf.readVarInt());
        assertEquals("COLOUR_LOCKED", buf.readUtf());
        assertFalse(buf.isReadable());
        assertEquals(0, EditRefusalPayload.Request.EDIT.id());
    }

    @Test
    void okAndAnUnknownVerdictAreRefused() {
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new EditRefusalPayload(
                                MENU_ID, EditRefusalPayload.Request.EDIT, EditVerdict.OK));
        assertThrows(DecoderException.class, () -> decode(0, "OK"));
        assertThrows(DecoderException.class, () -> decode(0, "NO_SUCH_VERDICT"));
        assertThrows(DecoderException.class, () -> decode(2, "NO_DRIVE"));
        assertEquals(EditVerdict.NO_DRIVE, decode(0, "NO_DRIVE").verdict());
    }

    private static EditRefusalPayload decode(int request, String verdict) {
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeVarInt(MENU_ID);
        buf.writeVarInt(request);
        buf.writeUtf(verdict);
        return EditRefusalPayload.STREAM_CODEC.decode(buf);
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return RegistryFriendlyByteBuf.decorator(RegistryAccess.EMPTY)
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
    }
}
