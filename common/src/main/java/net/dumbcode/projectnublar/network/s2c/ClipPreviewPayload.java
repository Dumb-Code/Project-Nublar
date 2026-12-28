package net.dumbcode.projectnublar.network.s2c;

import java.util.Objects;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server-to-client: play one clip on one dinosaur in place of every other clip, or end that ({@code
 * /projectnublar debug pose}). It goes to the operator who ran the command and to nobody else. The
 * server keeps nothing of it.
 *
 * <p>Immutable. A value out of the limits is refused, also at the decode.
 *
 * @param entityId the entity id of the animal
 * @param clip the name of the clip in the animation file of its model; empty for the end
 * @param ticks for how many client ticks it plays, at most {@link #MAX_PREVIEW_TICKS}; 0 for the
 *     end
 */
public record ClipPreviewPayload(int entityId, String clip, int ticks)
        implements CustomPacketPayload {
    /** The longest preview: 30 seconds. */
    public static final int MAX_PREVIEW_TICKS = 600;

    /** The payload id, {@code projectnublar:clip_preview}. */
    public static final Type<ClipPreviewPayload> TYPE =
            new Type<>(Constants.modLoc("clip_preview"));

    /** The animal, the clip, then the ticks. */
    public static final StreamCodec<RegistryFriendlyByteBuf, ClipPreviewPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    ClipPreviewPayload::entityId,
                    ByteBufCodecs.STRING_UTF8,
                    ClipPreviewPayload::clip,
                    ByteBufCodecs.VAR_INT,
                    ClipPreviewPayload::ticks,
                    ClipPreviewPayload::new);

    /** What the client does with the payload: nothing until the client set-up sets it. */
    private static Consumer<ClipPreviewPayload> handler = payload -> {};

    /**
     * Checks the limits.
     *
     * @throws NullPointerException if the clip is null
     * @throws IllegalArgumentException if the ticks are not 0 to {@link #MAX_PREVIEW_TICKS}
     */
    public ClipPreviewPayload {
        Objects.requireNonNull(clip, "clip");
        if (ticks < 0 || ticks > MAX_PREVIEW_TICKS) {
            throw new IllegalArgumentException(
                    "A preview has 0 to " + MAX_PREVIEW_TICKS + " ticks, not " + ticks);
        }
    }

    /**
     * Returns the payload that ends the preview of an animal.
     *
     * @param entityId the entity id of the animal
     */
    public static ClipPreviewPayload stop(int entityId) {
        return new ClipPreviewPayload(entityId, "", 0);
    }

    /**
     * Sets what the client does with the payload. The client set-up sets it once, because a class
     * outside the client packages cannot name the client's world.
     *
     * @param newHandler runs on the client thread
     */
    public static void setHandler(Consumer<ClipPreviewPayload> newHandler) {
        handler = Objects.requireNonNull(newHandler, "newHandler");
    }

    @Override
    public Type<ClipPreviewPayload> type() {
        return TYPE;
    }

    /** Hands the payload to the client's animal, on the client thread. */
    public void handle() {
        handler.accept(this);
    }
}
