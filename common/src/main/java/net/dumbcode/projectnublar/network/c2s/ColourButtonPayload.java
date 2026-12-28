package net.dumbcode.projectnublar.network.c2s;

import io.netty.buffer.ByteBuf;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

/**
 * Client-to-server: a press of Natural, Random or Reset in the colour control of the Edit tab. The
 * server answers with a colour try for the dinosaur that the tab shows, of the sex that its preview
 * draws. The vanilla button packet has no place for these two. Field order on the wire: the menu id
 * as a var-int, the button, the dinosaur, then the sex as a boolean, true for a male.
 *
 * <p>The server checks that the sender has this Sequencer's menu open and that the block is a
 * Sequencer ({@link SequencerPayloadChecks}), then the dinosaur ({@link
 * SequencerBlockEntity#checkShown}). A press changes nothing on the server.
 *
 * @param containerId the id of the menu whose colour control asked
 * @param button the pressed button
 * @param base the dinosaur that the Edit tab shows; the server refuses one that the Sequencer does
 *     not have now
 * @param shownSex the sex that the preview of the tab draws; the server reads it only while the
 *     player leaves the sex to chance
 */
public record ColourButtonPayload(
        int containerId, SequencerMenu.ColourButton button, EntityType<?> base, Gender shownSex)
        implements CustomPacketPayload {
    /** The payload id's path, for the log. */
    private static final String ID = "colour_button";

    /** The payload id, {@code projectnublar:colour_button}. */
    public static final Type<ColourButtonPayload> TYPE = new Type<>(Constants.modLoc(ID));

    private static final StreamCodec<ByteBuf, Gender> SEX_STREAM_CODEC =
            ByteBufCodecs.BOOL.map(
                    male -> male ? Gender.MALE : Gender.FEMALE, sex -> sex == Gender.MALE);

    /** The menu id, the button, the dinosaur, then the sex. */
    public static final StreamCodec<RegistryFriendlyByteBuf, ColourButtonPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    ColourButtonPayload::containerId,
                    SequencerMenu.ColourButton.STREAM_CODEC,
                    ColourButtonPayload::button,
                    EntityType.STREAM_CODEC,
                    ColourButtonPayload::base,
                    SEX_STREAM_CODEC,
                    ColourButtonPayload::shownSex,
                    ColourButtonPayload::new);

    /**
     * Checks that no component is null.
     *
     * @throws NullPointerException if the button, the dinosaur or the sex is null
     */
    public ColourButtonPayload {
        Objects.requireNonNull(button, "button");
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(shownSex, "shownSex");
    }

    @Override
    public Type<ColourButtonPayload> type() {
        return TYPE;
    }

    /**
     * Answers the press on the server thread (the loader adapter enqueues it). Does nothing and
     * logs one debug line when the sender has no Sequencer menu with this id open or the block is
     * no Sequencer. A dinosaur that the Sequencer does not have now is refused: the refusal is
     * logged ({@link SequencerPayloadChecks}), and the player gets no colour try.
     *
     * @param sender the player who sent the payload
     */
    public void handle(ServerPlayer sender) {
        SequencerBlockEntity sequencer =
                SequencerPayloadChecks.openSequencer(
                        sender, ID, containerId, menu -> menu.containerId == containerId);
        if (sequencer == null) {
            return;
        }
        EditVerdict verdict = sequencer.checkShown(base);
        if (verdict != EditVerdict.OK) {
            SequencerPayloadChecks.logRefusal(ID, sender, sequencer, verdict);
            return;
        }
        // The check of the open menu above lets only a Sequencer's menu through.
        ((SequencerMenu) sender.containerMenu).pressColourButton(sender, button, base, shownSex);
    }
}
