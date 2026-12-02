package net.dumbcode.projectnublar.network.s2c;

import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server-to-client: the linked-machine tabs of an open machine menu. The server's machine menu
 * sends it after the menu opens and again when the tabs change. Wire format: the menu id as a
 * var-int, the tab count as a var-int, then each tab.
 *
 * <p>Immutable. The decode refuses a count above {@link #MAX_TABS} before it reads or allocates
 * a tab.
 *
 * @param containerId the id of the menu that the tabs belong to
 * @param tabs        one tab per linked machine, in chain order, the open machine included; at
 *                    most {@link #MAX_TABS}
 */
public record MachineTabsPayload(int containerId, List<Tab> tabs) implements CustomPacketPayload {

    /** The most tabs that one payload carries. */
    public static final int MAX_TABS = 32;

    /** The payload id, {@code projectnublar:machine_tabs}. */
    public static final Type<MachineTabsPayload> TYPE =
            new Type<>(Constants.modLoc("machine_tabs"));

    /** The menu id, then the bounded tab list. */
    public static final StreamCodec<RegistryFriendlyByteBuf, MachineTabsPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, MachineTabsPayload::containerId,
                    Tab.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_TABS)), MachineTabsPayload::tabs,
                    MachineTabsPayload::new);

    /**
     * Keeps an unmodifiable copy of the tabs.
     *
     * @throws NullPointerException     if {@code tabs} or one of its tabs is null
     * @throws IllegalArgumentException if {@code tabs} holds more than {@link #MAX_TABS} tabs
     */
    public MachineTabsPayload {
        tabs = List.copyOf(tabs);
        if (tabs.size() > MAX_TABS) {
            throw new IllegalArgumentException("A machine tab list carries at most " + MAX_TABS
                    + " tabs, not " + tabs.size());
        }
    }

    @Override
    public Type<MachineTabsPayload> type() {
        return TYPE;
    }

    /**
     * One linked machine. Wire format: the master cell, the machine's name as a UTF-8 string of at
     * most {@link #MAX_NAME_LENGTH} characters, then the reach as one byte.
     *
     * @param master  the machine's master cell
     * @param machine the machine's name, as in its definition; the client finds the tab's sprites
     *                and name with it
     * @param inReach true when the player is near enough to open the machine's menu
     */
    public record Tab(BlockPos master, String machine, boolean inReach) {
        /** The longest machine name that a tab carries. */
        public static final int MAX_NAME_LENGTH = 64;

        /** The master cell, the bounded name, then the reach. */
        public static final StreamCodec<RegistryFriendlyByteBuf, Tab> STREAM_CODEC =
                StreamCodec.composite(
                        BlockPos.STREAM_CODEC, Tab::master,
                        ByteBufCodecs.stringUtf8(MAX_NAME_LENGTH), Tab::machine,
                        ByteBufCodecs.BOOL, Tab::inReach,
                        Tab::new);

        /**
         * Keeps an immutable copy of the master cell.
         *
         * @throws NullPointerException     if {@code master} or {@code machine} is null
         * @throws IllegalArgumentException if {@code machine} is longer than
         *                                  {@link #MAX_NAME_LENGTH} characters
         */
        public Tab {
            master = Objects.requireNonNull(master, "master").immutable();
            Objects.requireNonNull(machine, "machine");
            if (machine.length() > MAX_NAME_LENGTH) {
                throw new IllegalArgumentException("A machine tab name has at most "
                        + MAX_NAME_LENGTH + " characters, not " + machine.length());
            }
        }
    }
}
