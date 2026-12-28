package net.dumbcode.projectnublar.network;

import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.data.AnimalCardReloadListener;
import net.dumbcode.projectnublar.data.GeneDataReloadListener;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.network.c2s.BasePickPayload;
import net.dumbcode.projectnublar.network.c2s.ColourButtonPayload;
import net.dumbcode.projectnublar.network.c2s.DeckPlacePayload;
import net.dumbcode.projectnublar.network.c2s.MoveIncubatorEggPacket;
import net.dumbcode.projectnublar.network.c2s.PlaceIncubatorEggPacket;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.dumbcode.projectnublar.network.c2s.SwitchMachineTabPayload;
import net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.dumbcode.projectnublar.network.s2c.AnimalCardSyncPayload;
import net.dumbcode.projectnublar.network.s2c.ClipPreviewPayload;
import net.dumbcode.projectnublar.network.s2c.ColourTrialPayload;
import net.dumbcode.projectnublar.network.s2c.DeckRiderPayload;
import net.dumbcode.projectnublar.network.s2c.EditAnswerPayload;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.dumbcode.projectnublar.network.s2c.GeneDataSyncPayload;
import net.dumbcode.projectnublar.network.s2c.GrowthClockPayload;
import net.dumbcode.projectnublar.network.s2c.MachineTabsPayload;
import net.dumbcode.projectnublar.network.s2c.SpeciesSyncPayload;
import net.dumbcode.projectnublar.network.s2c.VehicleCorrectionPayload;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * The mod's payloads, for the loader modules to register. Each loader registers every
 * {@link #SERVERBOUND} entry and runs its handler on the server thread, and registers every
 * {@link #CLIENTBOUND} entry: the payload type on both sides, the handler in its client-only code,
 * which runs it on the client thread.
 */
public final class NublarPayloads {

    /**
     * One payload: its id, its stream codec and the server-side handler.
     *
     * @param type    the payload id
     * @param codec   writes and reads the payload
     * @param handler runs the payload on the server thread for the player who sent it
     * @param <T>     the payload record
     */
    public record Entry<T extends CustomPacketPayload>(
            CustomPacketPayload.Type<T> type,
            StreamCodec<RegistryFriendlyByteBuf, T> codec,
            BiConsumer<T, ServerPlayer> handler) {
    }

    /**
     * One server-to-client payload: its id, its stream codec and the client-side handler. The
     * handler is common code and names no client class, so a dedicated server can load it.
     *
     * @param type    the payload id
     * @param codec   writes and reads the payload
     * @param handler runs the payload on the client thread
     * @param <T>     the payload record
     */
    public record ClientboundEntry<T extends CustomPacketPayload>(
            CustomPacketPayload.Type<T> type,
            StreamCodec<RegistryFriendlyByteBuf, T> codec,
            Consumer<T> handler) {
    }

    /** The client-to-server payloads, in the order the 1.20.1 code registered them. */
    public static final List<Entry<?>> SERVERBOUND = List.of(
            new Entry<>(UpdateEditInfoPacket.TYPE, UpdateEditInfoPacket.STREAM_CODEC,
                    (packet, sender) -> packet.handle(sender, SpeciesRegistry::get)),
            new Entry<>(PlaceIncubatorEggPacket.TYPE, PlaceIncubatorEggPacket.STREAM_CODEC,
                    PlaceIncubatorEggPacket::handle),
            new Entry<>(MoveIncubatorEggPacket.TYPE, MoveIncubatorEggPacket.STREAM_CODEC,
                    MoveIncubatorEggPacket::handle),
            new Entry<>(SwitchMachineTabPayload.TYPE, SwitchMachineTabPayload.STREAM_CODEC,
                    SwitchMachineTabPayload::handle),
            new Entry<>(SaveColourPresetPacket.TYPE, SaveColourPresetPacket.STREAM_CODEC,
                    (packet, sender) -> packet.handle(sender, SpeciesRegistry::get)),
            new Entry<>(BasePickPayload.TYPE, BasePickPayload.STREAM_CODEC,
                    (packet, sender) -> packet.handle(sender, SpeciesRegistry::get)),
            new Entry<>(ColourButtonPayload.TYPE, ColourButtonPayload.STREAM_CODEC,
                    ColourButtonPayload::handle),
            new Entry<>(VehicleStatePayload.TYPE, VehicleStatePayload.STREAM_CODEC,
                    VehicleStatePayload::handle),
            new Entry<>(VehicleActionPayload.TYPE, VehicleActionPayload.STREAM_CODEC,
                    VehicleActionPayload::handle),
            new Entry<>(DeckPlacePayload.TYPE, DeckPlacePayload.STREAM_CODEC,
                    DeckPlacePayload::handle));

    /** The server-to-client payloads. */
    public static final List<ClientboundEntry<?>> CLIENTBOUND = List.of(
            new ClientboundEntry<>(SpeciesSyncPayload.TYPE, SpeciesSyncPayload.STREAM_CODEC,
                    NublarPayloads::acceptSpeciesSync),
            new ClientboundEntry<>(MachineTabsPayload.TYPE, MachineTabsPayload.STREAM_CODEC,
                    MachineMenu::acceptClientTabs),
            new ClientboundEntry<>(AnimalCardSyncPayload.TYPE, AnimalCardSyncPayload.STREAM_CODEC,
                    AnimalCardReloadListener::acceptSyncPayload),
            new ClientboundEntry<>(GeneDataSyncPayload.TYPE, GeneDataSyncPayload.STREAM_CODEC,
                    GeneDataReloadListener::acceptSyncPayload),
            new ClientboundEntry<>(ColourTrialPayload.TYPE, ColourTrialPayload.STREAM_CODEC,
                    NublarPayloads::acceptColourTrial),
            new ClientboundEntry<>(EditAnswerPayload.TYPE, EditAnswerPayload.STREAM_CODEC,
                    NublarPayloads::acceptEditAnswer),
            new ClientboundEntry<>(EditViewPayload.TYPE, EditViewPayload.STREAM_CODEC,
                    NublarPayloads::acceptEditView),
            new ClientboundEntry<>(GrowthClockPayload.TYPE, GrowthClockPayload.STREAM_CODEC,
                    GrowthClockPayload::handle),
            new ClientboundEntry<>(VehicleCorrectionPayload.TYPE,
                    VehicleCorrectionPayload.STREAM_CODEC, VehicleCorrectionPayload::handle),
            new ClientboundEntry<>(DeckRiderPayload.TYPE, DeckRiderPayload.STREAM_CODEC,
                    DeckRiderPayload::handle),
            new ClientboundEntry<>(ClipPreviewPayload.TYPE, ClipPreviewPayload.STREAM_CODEC,
                    ClipPreviewPayload::handle));

    static {
        // Both loaders load this class to register the payloads, before a server starts.
        GrowthClockPayload.installSender();
    }

    /**
     * What the client does with each colour try from the server ({@link #acceptColourTrial});
     * nothing until the client set-up sets it. Set and read on the client thread only.
     */
    private static Consumer<ColourTrialPayload> colourTrialListener = payload -> {
    };

    /**
     * What the client does with each answer to a packet of the Edit tab ({@link
     * #acceptEditAnswer}); nothing until the client set-up sets it. Set and read on the client
     * thread only.
     */
    private static Consumer<EditAnswerPayload> editAnswerListener = payload -> {
    };

    /**
     * What the client does with each view of the Edit tab ({@link #acceptEditView}); nothing until
     * the client set-up sets it. Set and read on the client thread only.
     */
    private static Consumer<EditViewPayload> editViewListener = payload -> {
    };

    private NublarPayloads() {
    }

    /**
     * Sets what the client does with each colour try that the server sends: each loader's client
     * set-up hands it to the Sequencer screen, so no common class names the screen. Call it on the
     * client thread.
     *
     * @param listener takes the try for the open Sequencer screen
     */
    public static void setColourTrialListener(Consumer<ColourTrialPayload> listener) {
        colourTrialListener = Objects.requireNonNull(listener, "listener");
    }

    /**
     * Sets what the client does with the server's messages to the Edit tab (F1.5b Task 16): each
     * loader's client set-up hands the answers and the views to the Sequencer screen, as {@link
     * #setColourTrialListener} does. Call it on the client thread.
     *
     * @param answers takes each answer to an edit packet or a "Save preset" of the open screen
     * @param views takes each view of the open screen's menu
     */
    public static void setEditListeners(
            Consumer<EditAnswerPayload> answers, Consumer<EditViewPayload> views) {
        editAnswerListener = Objects.requireNonNull(answers, "answers");
        editViewListener = Objects.requireNonNull(views, "views");
    }

    /**
     * Hands one chunk of the server's species snapshot to the registry, which installs the
     * snapshot when it has every chunk. It lives here, not on the payload, so that {@code
     * network.s2c} does not depend on {@code data}, which builds the payload.
     */
    private static void acceptSpeciesSync(SpeciesSyncPayload payload) {
        SpeciesRegistry.acceptSync(payload);
    }

    /** Hands a colour try from the server to the client listener, on the client thread. */
    private static void acceptColourTrial(ColourTrialPayload payload) {
        colourTrialListener.accept(payload);
    }

    /** Hands an answer to a packet of the Edit tab to the client listener, on the client thread. */
    private static void acceptEditAnswer(EditAnswerPayload payload) {
        editAnswerListener.accept(payload);
    }

    /** Hands a view of the Edit tab to the client listener, on the client thread. */
    private static void acceptEditView(EditViewPayload payload) {
        editViewListener.accept(payload);
    }
}
