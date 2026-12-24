package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import net.minecraft.network.chat.Component;

/**
 * The most urgent need of an animal, as the one synced byte that the server sends (design D33). The
 * ids are a frozen contract, as those of {@link DinoActivity}.
 */
public enum UrgentNeed {
    /** No need is urgent. */
    NONE(0),
    /** It wants food. */
    HUNGER(1),
    /** It wants water. */
    THIRST(2),
    /** It is tired. */
    REST(3);

    private static final UrgentNeed[] ALL = values();

    private final byte id;
    private final String translationKey;

    UrgentNeed(int id) {
        this.id = (byte) id;
        this.translationKey = "debug.projectnublar.need." + name().toLowerCase(Locale.ROOT);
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
     * Returns the need of an id.
     *
     * @param id the id
     * @return the need; {@link #NONE} for an id that no need has
     */
    public static UrgentNeed byId(int id) {
        for (UrgentNeed need : ALL) {
            if (need.id == id) {
                return need;
            }
        }
        return NONE;
    }

    /**
     * Returns the name of a synced byte for a player to read.
     *
     * @param synced the byte as the animal holds it; it counts as 0 to 255
     * @return the need's name, or {@code unknown (n)} for an id that no need has
     */
    public static Component textOf(byte synced) {
        int id = Byte.toUnsignedInt(synced);
        UrgentNeed need = byId(id);
        return need.id == id
                ? Component.translatable(need.translationKey)
                : Component.translatable(DinoActivity.UNKNOWN_KEY, id);
    }
}
