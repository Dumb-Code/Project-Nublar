package net.dumbcode.projectnublar.api.dinosaur;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What the server answers to a press of a colour button of the Edit tab (F1.5 Task 11): which
 * button made the colour try, or {@link #LOCKED}. A try changes nothing on the server; only Apply,
 * through the checked edit packet, changes the genome.
 */
public enum ColourTrialResult {
    /** Natural: a roll of the species' palettes on the server random. */
    NATURAL(0),
    /** Random: a roll of each colour layer inside the no-neon ranges on the server random. */
    RANDOM(1),
    /** Reset: the species default, every layer unset. */
    RESET(2),
    /** Natural or Random while the drive has not isolated the colour gene: no colours. */
    LOCKED(3);

    private static final ColourTrialResult[] allResults = values();

    /** The result on the wire, by its own id, never by its place in the enum. */
    public static final StreamCodec<ByteBuf, ColourTrialResult> STREAM_CODEC =
            ByteBufCodecs.idMapper(ColourTrialResult::byId, ColourTrialResult::id);

    private final int id;

    ColourTrialResult(int id) {
        this.id = id;
    }

    /** Returns the result's id on the wire. */
    public int id() {
        return this.id;
    }

    private static ColourTrialResult byId(int id) {
        for (ColourTrialResult result : allResults) {
            if (result.id == id) {
                return result;
            }
        }
        throw new DecoderException("unknown colour trial result id " + id);
    }
}
