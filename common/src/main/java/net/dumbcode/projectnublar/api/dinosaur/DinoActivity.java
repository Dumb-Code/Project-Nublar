package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/**
 * What an animal does now, as the one synced byte that the server sends (design D33). The ids are a
 * frozen contract: other code reads them from the network, so a new activity gets a new id and no
 * id changes its meaning.
 */
public enum DinoActivity {
    /** The base behaviours, which always run. */
    CORE(0),
    /** It keeps away from a danger. */
    AVOID(1),
    /** It has an attack target. */
    FIGHT(2),
    /** It looks for prey. */
    HUNT(3),
    /** It eats or drinks. */
    FEED(4),
    /** It rests or sits. */
    REST(5),
    /** It travels with its herd. */
    HERD_TRAVEL(6),
    /** It breeds. */
    BREED(7),
    /** It does something with its group. */
    SOCIAL(8),
    /** Nothing of the above. */
    IDLE(9);

    /** The text of an id that no constant has; its argument is the id. */
    public static final String UNKNOWN_KEY = "debug.projectnublar.unknown";

    private static final DinoActivity[] ALL = values();

    private final byte id;
    private final String translationKey;

    DinoActivity(int id) {
        this.id = (byte) id;
        this.translationKey = "debug.projectnublar.activity." + name().toLowerCase(Locale.ROOT);
    }

    /** Returns the id that goes over the network. */
    public byte id() {
        return id;
    }

    /** Returns the translation key of the name that the Debug Stick shows. */
    public String translationKey() {
        return translationKey;
    }

    /**
     * Returns the activity of an id.
     *
     * @param id the id
     * @return the activity; {@link #IDLE} for an id that no activity has
     */
    public static DinoActivity byId(int id) {
        for (DinoActivity activity : ALL) {
            if (activity.id == id) {
                return activity;
            }
        }
        return IDLE;
    }

    /**
     * Returns the name of a synced byte for a player to read.
     *
     * @param synced the byte as the animal holds it; it counts as 0 to 255
     * @return the activity's name, or {@code unknown (n)} for an id that no activity has
     */
    public static Component textOf(byte synced) {
        int id = Byte.toUnsignedInt(synced);
        DinoActivity activity = byId(id);
        return activity.id == id
                ? Component.translatable(activity.translationKey)
                : Component.translatable(UNKNOWN_KEY, id);
    }
}
