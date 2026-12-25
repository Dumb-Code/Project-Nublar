package net.dumbcode.projectnublar.client;

import dev.architectury.event.events.client.ClientTooltipEvent;
import net.dumbcode.projectnublar.TooltipFamily;

/** What both loaders register at the start of the client. */
public class CommonClientClass {

    /** Registers the common client events. Once, at client start. */
    public static void initClient() {
        ClientTooltipEvent.ITEM.register(TooltipFamily::colourTooltip);
    }
}
