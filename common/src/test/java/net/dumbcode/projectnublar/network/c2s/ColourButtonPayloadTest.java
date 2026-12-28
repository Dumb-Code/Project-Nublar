package net.dumbcode.projectnublar.network.c2s;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.block.entity.SequencerMenu.ColourButton;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link ColourButtonPayload}, a press of Natural, Random or Reset in the colour control: the wire
 * format. The GameTests of the colour buttons press them on a server.
 */
class ColourButtonPayloadTest {
    private static final int MENU_ID = 3;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void eachButtonRoundTripsWithTheShownDinosaur() {
        for (ColourButton button : ColourButton.values()) {
            for (Gender sex : Gender.values()) {
                ColourButtonPayload payload =
                        new ColourButtonPayload(MENU_ID, button, EntityTypes.HORSE, sex);
                RegistryFriendlyByteBuf buf = newBuffer();

                ColourButtonPayload.STREAM_CODEC.encode(buf, payload);

                assertEquals(payload, ColourButtonPayload.STREAM_CODEC.decode(buf));
                assertEquals(0, buf.readableBytes(), "the decoder left bytes of " + button);
            }
        }
    }

    /** The menu id, the button's id (0 Natural, 1 Random, 2 Reset), the dinosaur, then its sex. */
    @Test
    void theButtonsKeepTheirIds() {
        assertEquals(ColourButton.NATURAL, decode(0).button());
        assertEquals(ColourButton.RANDOM, decode(1).button());
        assertEquals(ColourButton.RESET, decode(2).button());
        assertThrows(DecoderException.class, () -> decode(3));
        assertThrows(DecoderException.class, () -> decode(-1));
    }

    private static ColourButtonPayload decode(int buttonId) {
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeVarInt(MENU_ID);
        buf.writeVarInt(buttonId);
        EntityType.STREAM_CODEC.encode(buf, EntityTypes.HORSE);
        buf.writeBoolean(true);
        return ColourButtonPayload.STREAM_CODEC.decode(buf);
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return RegistryFriendlyByteBuf.decorator(
                        RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY))
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
    }
}
