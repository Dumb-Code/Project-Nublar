package net.dumbcode.projectnublar.client;

import dev.architectury.event.events.client.ClientTooltipEvent;
import net.dumbcode.projectnublar.TooltipFamily;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.network.s2c.ClipPreviewPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

/** What both loaders register at the start of the client. */
public class CommonClientClass {

    /** Registers the common client events and payload handlers. Once, at client start. */
    public static void initClient() {
        ClientTooltipEvent.ITEM.register(TooltipFamily::colourTooltip);
        ClipPreviewPayload.setHandler(CommonClientClass::previewClip);
    }

    /** Plays the clip on the animal, or ends it. Does nothing with no such animal here. */
    private static void previewClip(ClipPreviewPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null && level.getEntity(payload.entityId()) instanceof Dinosaur animal) {
            animal.previewClip(payload.clip(), payload.ticks());
        }
    }
}
