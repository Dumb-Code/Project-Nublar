package net.dumbcode.projectnublar.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.network.c2s.SwitchMachineTabPayload;
import net.dumbcode.projectnublar.network.s2c.MachineTabsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The two linked-machine tab payloads must read back exactly what they wrote, and the tab list
 * must refuse more than {@link MachineTabsPayload#MAX_TABS} tabs before it allocates them.
 */
class MachineTabPayloadsTest {

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void roundTrip() {
        MachineTabsPayload tabs = new MachineTabsPayload(7, List.of(
                new MachineTabsPayload.Tab(new BlockPos(1, 64, -3), "processor", true),
                new MachineTabsPayload.Tab(new BlockPos(-20, 70, 5), "incubator", false)));
        RegistryFriendlyByteBuf buf = newBuffer();
        MachineTabsPayload.STREAM_CODEC.encode(buf, tabs);
        assertEquals(tabs, MachineTabsPayload.STREAM_CODEC.decode(buf));
        assertEquals(0, buf.readableBytes(), "the tab list decoder must read every byte");

        SwitchMachineTabPayload change = new SwitchMachineTabPayload(7, new BlockPos(-20, 70, 5));
        RegistryFriendlyByteBuf changeBuf = newBuffer();
        SwitchMachineTabPayload.STREAM_CODEC.encode(changeBuf, change);
        assertEquals(change, SwitchMachineTabPayload.STREAM_CODEC.decode(changeBuf));
        assertEquals(0, changeBuf.readableBytes(), "the tab switch decoder must read every byte");
    }

    /**
     * The wire bytes of 33 valid tabs fail the decode with a {@link DecoderException}, which the
     * list bound throws after it reads the count and before it reads a tab; 32 decode. The
     * constructor refuses 33 on the sending side as well.
     */
    @Test
    void aListAbove32IsRejected() {
        int max = MachineTabsPayload.MAX_TABS;
        assertEquals(32, max);
        assertEquals(max, MachineTabsPayload.STREAM_CODEC.decode(wireBytes(max)).tabs().size());

        RegistryFriendlyByteBuf tooMany = wireBytes(max + 1);
        assertThrows(DecoderException.class, () -> MachineTabsPayload.STREAM_CODEC.decode(tooMany));
        assertThrows(IllegalArgumentException.class,
                () -> new MachineTabsPayload(1, tabs(max + 1)));
    }

    /** The wire format written by hand: the menu id, the count, then {@code count} tabs. */
    private static RegistryFriendlyByteBuf wireBytes(int count) {
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeVarInt(1);
        buf.writeVarInt(count);
        for (MachineTabsPayload.Tab tab : tabs(count)) {
            MachineTabsPayload.Tab.STREAM_CODEC.encode(buf, tab);
        }
        return buf;
    }

    private static List<MachineTabsPayload.Tab> tabs(int count) {
        List<MachineTabsPayload.Tab> tabs = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            tabs.add(new MachineTabsPayload.Tab(new BlockPos(i, 64, 0), "processor", true));
        }
        return tabs;
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return RegistryFriendlyByteBuf.decorator(RegistryAccess.EMPTY)
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
    }
}
