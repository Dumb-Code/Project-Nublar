package net.dumbcode.projectnublar.api.util;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import java.nio.charset.StandardCharsets;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.StreamCodec;

/**
 * Texts on the wire with a bound in bytes. Vanilla's {@code ByteBufCodecs.stringUtf8} counts
 * characters, and one character can take three bytes, so its texts can take three times the bound
 * in bytes. The wire format is the same: the byte length as a var-int, then the UTF-8 bytes.
 */
public final class BoundedText {
    private BoundedText() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the codec of a text of at most {@code maxBytes} UTF-8 bytes. The decode refuses a
     * longer length with a {@link DecoderException} before it reads or allocates the text, and the
     * encode refuses a longer text with an {@link EncoderException} before it writes a byte.
     *
     * @param maxBytes the most UTF-8 bytes of the text, without the length in front of it
     * @return the codec
     * @throws IllegalArgumentException if {@code maxBytes} is negative
     */
    public static StreamCodec<ByteBuf, String> utf8(int maxBytes) {
        if (maxBytes < 0) {
            throw new IllegalArgumentException("A text cannot have " + maxBytes + " bytes");
        }
        return StreamCodec.of(
                (output, text) -> write(output, text, maxBytes), input -> read(input, maxBytes));
    }

    private static String read(ByteBuf input, int maxBytes) {
        int length = VarInt.read(input);
        if (length < 0 || length > maxBytes) {
            throw new DecoderException(
                    "A text of " + length + " bytes; at most " + maxBytes + " are allowed");
        }
        if (length > input.readableBytes()) {
            throw new DecoderException(
                    "A text of " + length + " bytes with " + input.readableBytes() + " left");
        }
        String text = input.toString(input.readerIndex(), length, StandardCharsets.UTF_8);
        input.skipBytes(length);
        return text;
    }

    private static void write(ByteBuf output, String text, int maxBytes) {
        int length = ByteBufUtil.utf8Bytes(text);
        if (length > maxBytes) {
            throw new EncoderException(
                    "A text of "
                            + length
                            + " bytes; at most "
                            + maxBytes
                            + " are allowed: "
                            + text);
        }
        VarInt.write(output, length);
        ByteBufUtil.writeUtf8(output, text);
    }
}
