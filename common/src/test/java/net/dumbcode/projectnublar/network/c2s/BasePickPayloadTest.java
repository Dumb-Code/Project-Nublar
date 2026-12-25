package net.dumbcode.projectnublar.network.c2s;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link BasePickPayload}, a base pick or a press of Begin: the wire format. The GameTests of Begin
 * ({@code beginprintsthegenomeofthedriveintheslot}, {@code
 * adrivewithoutthebaseprintsitsowndinosaur}) run its handler on a server.
 */
class BasePickPayloadTest {
    private static final BlockPos POS = new BlockPos(3, 64, -5);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** Begin names the dinosaur and the view version of its screen; -1 is a screen with no view. */
    @Test
    void aBeginRoundTripsWithItsDinosaurAndItsViewVersion() {
        List<Optional<EntityType<?>>> picks =
                List.of(Optional.of(EntityTypes.HORSE), Optional.empty());
        for (Optional<EntityType<?>> pick : picks) {
            for (int version : new int[] {-1, 0, 300, Integer.MAX_VALUE}) {
                BasePickPayload begin = new BasePickPayload(POS, pick, true, version);
                RegistryFriendlyByteBuf buf = newBuffer();

                BasePickPayload.STREAM_CODEC.encode(buf, begin);

                assertEquals(begin, BasePickPayload.STREAM_CODEC.decode(buf));
                assertEquals(0, buf.readableBytes(), "the decoder left bytes");
            }
        }
    }

    /** The position, the pick, the Begin flag, then the view version as a var-int. */
    @Test
    void theViewVersionIsTheLastField() {
        RegistryFriendlyByteBuf buf = newBuffer();
        BlockPos.STREAM_CODEC.encode(buf, POS);
        buf.writeBoolean(true);
        EntityType.STREAM_CODEC.encode(buf, EntityTypes.DONKEY);
        buf.writeBoolean(true);
        buf.writeVarInt(12);

        BasePickPayload begin = BasePickPayload.STREAM_CODEC.decode(buf);

        assertEquals(POS, begin.pos());
        assertEquals(Optional.of(EntityTypes.DONKEY), begin.picked());
        assertTrue(begin.begin());
        assertEquals(12, begin.viewVersion());
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return RegistryFriendlyByteBuf.decorator(
                        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY))
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
    }
}
