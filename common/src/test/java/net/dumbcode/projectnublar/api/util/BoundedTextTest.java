package net.dumbcode.projectnublar.api.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.ByteBufCodecs;
import org.junit.jupiter.api.Test;

/** A bounded text reads back at its bound, and both sides refuse one that is a byte longer. */
class BoundedTextTest {
    private static final int BOUND = 32;

    @Test
    void aTextAtItsBoundReadsBack() {
        for (String text : new String[] {"", "x".repeat(32), "€".repeat(10) + "xy"}) {
            ByteBuf buf = Unpooled.buffer();

            BoundedText.utf8(BOUND).encode(buf, text);

            assertEquals(text, ByteBufCodecs.STRING_UTF8.decode(buf.duplicate()), "vanilla's form");
            assertEquals(text, BoundedText.utf8(BOUND).decode(buf));
            assertEquals(0, buf.readableBytes());
        }
    }

    /** With no bytes behind the length, a check that came later would name the missing bytes. */
    @Test
    void aLengthAboveTheBoundIsRefusedBeforeAnyRead() {
        assertLengthRefused(2_000_000);
        assertLengthRefused(BOUND + 1);
        assertLengthRefused(-1);
    }

    private static void assertLengthRefused(int length) {
        ByteBuf buf = Unpooled.buffer();
        VarInt.write(buf, length);

        DecoderException refused =
                assertThrows(DecoderException.class, () -> BoundedText.utf8(BOUND).decode(buf));

        assertTrue(refused.getMessage().contains("at most 32"), refused.getMessage());
    }

    @Test
    void aLengthPastTheEndOfTheBufferIsRefused() {
        ByteBuf buf = Unpooled.buffer();
        VarInt.write(buf, 5);
        buf.writeByte('x');

        assertThrows(DecoderException.class, () -> BoundedText.utf8(BOUND).decode(buf));
    }

    @Test
    void threeByteCharactersCountAsThreeBytes() {
        String thirtyThreeBytes = "€".repeat(11);
        ByteBuf buf = Unpooled.buffer();
        ByteBufCodecs.STRING_UTF8.encode(buf, thirtyThreeBytes);

        assertThrows(DecoderException.class, () -> BoundedText.utf8(BOUND).decode(buf));
        assertThrows(
                EncoderException.class,
                () -> BoundedText.utf8(BOUND).encode(Unpooled.buffer(), thirtyThreeBytes));
    }

    @Test
    void aLongerTextIsRefusedOnWrite() {
        ByteBuf buf = Unpooled.buffer();

        assertThrows(
                EncoderException.class, () -> BoundedText.utf8(BOUND).encode(buf, "x".repeat(33)));

        assertEquals(0, buf.readableBytes(), "a refused text leaves nothing on the wire");
    }
}
