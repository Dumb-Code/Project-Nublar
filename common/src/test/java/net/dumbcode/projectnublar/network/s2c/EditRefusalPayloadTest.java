package net.dumbcode.projectnublar.network.s2c;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
 * {@link EditRefusalPayload}, the server's refusal of an edit packet (F1.5 Task 20): each verdict
 * but OK reads back as written, and OK or an unknown verdict fails on both sides.
 */
class EditRefusalPayloadTest {
    private static final int MENU_ID = 7;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void eachRefusalRoundTrips() {
        for (EditVerdict verdict : EditVerdict.values()) {
            if (verdict != EditVerdict.OK) {
                EditRefusalPayload refusal = new EditRefusalPayload(MENU_ID, verdict);
                RegistryFriendlyByteBuf buf = newBuffer();
                EditRefusalPayload.STREAM_CODEC.encode(buf, refusal);
                assertEquals(refusal, EditRefusalPayload.STREAM_CODEC.decode(buf));
            }
        }
    }

    @Test
    void okAndAnUnknownVerdictAreRefused() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new EditRefusalPayload(MENU_ID, EditVerdict.OK));
        RegistryFriendlyByteBuf ok = newBuffer();
        ok.writeVarInt(MENU_ID);
        ok.writeVarInt(EditVerdict.OK.ordinal());
        assertThrows(DecoderException.class, () -> EditRefusalPayload.STREAM_CODEC.decode(ok));
        RegistryFriendlyByteBuf unknown = newBuffer();
        unknown.writeVarInt(MENU_ID);
        unknown.writeVarInt(EditVerdict.values().length);
        assertThrows(DecoderException.class, () -> EditRefusalPayload.STREAM_CODEC.decode(unknown));
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return RegistryFriendlyByteBuf.decorator(RegistryAccess.EMPTY)
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
    }
}
