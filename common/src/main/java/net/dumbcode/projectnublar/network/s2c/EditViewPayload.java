package net.dumbcode.projectnublar.network.s2c;

import net.dumbcode.projectnublar.Constants;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server-to-client: the Edit tab's view of the Sequencer for the player of one open menu (F1.5b
 * Task 16, D927). The menu sends it when it opens, and when the Sequencer's view version or its
 * stored genome changes; the handler of a stale edit sends it again. The screen keeps the last one
 * of its menu and sends its version back with each edit and each "Save preset", so the server
 * refuses one made on older data. Wire format: the menu id, then the view version, each as a
 * var-int. Immutable.
 *
 * @param containerId the id of the menu that the view is for
 * @param viewVersion the Sequencer's view version ({@code SequencerBlockEntity#viewVersion})
 */
public record EditViewPayload(int containerId, int viewVersion) implements CustomPacketPayload {
    /** The payload id, {@code projectnublar:edit_view}. */
    public static final Type<EditViewPayload> TYPE = new Type<>(Constants.modLoc("edit_view"));

    /** The menu id, then the view version. */
    public static final StreamCodec<RegistryFriendlyByteBuf, EditViewPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    EditViewPayload::containerId,
                    ByteBufCodecs.VAR_INT,
                    EditViewPayload::viewVersion,
                    EditViewPayload::new);

    @Override
    public Type<EditViewPayload> type() {
        return TYPE;
    }
}
