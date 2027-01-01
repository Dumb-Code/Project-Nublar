package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.registry.ActivityInit;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.schedule.Activity;
import org.jetbrains.annotations.Nullable;

/**
 * What an animal does now, as the one synced byte that the server sends (design D33). The ids are a
 * frozen contract: other code reads them from the network, so a new activity gets a new id and no
 * id changes its meaning.
 *
 * <p>Each constant is one rung of the ladder of the dinosaur brain and belongs to one brain {@link
 * Activity}. The brain activities come from the registries, so only {@link #of}, {@link #activity}
 * and {@link #checkActivities} need them; the rest works without.
 */
public enum DinoActivity {
    /** The base behaviours, which always run. */
    CORE(0, () -> Activity.CORE),
    /** It keeps away from a danger. */
    AVOID(1, () -> Activity.AVOID),
    /** It has an attack target. */
    FIGHT(2, () -> Activity.FIGHT),
    /** It looks for prey. */
    HUNT(3, () -> ActivityInit.HUNT.getOrNull()),
    /** It eats or drinks. */
    FEED(4, () -> ActivityInit.FEED.getOrNull()),
    /** It rests or sits. */
    REST(5, () -> Activity.REST),
    /** It travels with its herd. */
    HERD_TRAVEL(6, () -> ActivityInit.HERD_TRAVEL.getOrNull()),
    /** It breeds. */
    BREED(7, () -> ActivityInit.BREED.getOrNull()),
    /** It does something with its group. */
    SOCIAL(8, () -> ActivityInit.SOCIAL.getOrNull()),
    /** Nothing of the above. */
    IDLE(9, () -> Activity.IDLE);

    /** The text of an id that no constant has; its argument is the id. */
    public static final String UNKNOWN_KEY = "debug.projectnublar.unknown";

    private static final DinoActivity[] ALL = values();

    private final byte id;
    private final String translationKey;

    /** Reads the brain activity, or null while the registry does not hold it. */
    private final Supplier<Activity> registered;

    /**
     * The brain activity from the first read that found it, because a read of the registry makes an
     * object. Two threads that read at the same time find the same one.
     */
    private volatile @Nullable Activity found;

    /**
     * Creates a rung.
     *
     * @param id the id that goes over the network
     * @param registered reads the brain activity; a lambda, because a method reference would load
     *     the registries together with this enum
     */
    DinoActivity(int id, Supplier<Activity> registered) {
        this.id = (byte) id;
        this.translationKey = "debug.projectnublar.activity." + name().toLowerCase(Locale.ROOT);
        this.registered = registered;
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
     * Returns the brain activity of this constant. It works after the registries only.
     *
     * @return the brain activity
     * @throws IllegalStateException if the registry does not hold the activity
     */
    public Activity activity() {
        Activity activity = found;
        if (activity == null) {
            activity = registered.get();
            if (activity == null) {
                throw new IllegalStateException(name() + " has no activity in the registry");
            }
            found = activity;
        }
        return activity;
    }

    /**
     * Returns the constant of a brain activity. It works after the registries only.
     *
     * @param activity the brain activity
     * @return its constant, or null for one that is not on the ladder
     * @throws IllegalStateException if the registry does not hold an activity of the ladder
     */
    public static @Nullable DinoActivity of(Activity activity) {
        for (DinoActivity constant : ALL) {
            if (constant.activity().equals(activity)) {
                return constant;
            }
        }
        return null;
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

    /**
     * Checks the ids and the translation keys of the table. It needs no registry.
     *
     * @throws IllegalStateException if two constants share an id or a translation key, or if a
     *     translation key is blank; the message names the constants
     */
    public static void checkTable() {
        List<Row> rows = new ArrayList<>(ALL.length);
        for (DinoActivity constant : ALL) {
            rows.add(new Row(constant.name(), constant.id, constant.translationKey));
        }
        checkTable(rows);
    }

    /** The check of {@link #checkTable()} on any rows, so that a test can give it a wrong table. */
    static void checkTable(List<Row> rows) {
        Map<Integer, String> namesById = new HashMap<>();
        Map<String, String> namesByKey = new HashMap<>();
        List<String> faults = new ArrayList<>();
        for (Row row : rows) {
            String sameId = namesById.putIfAbsent(row.id(), row.name());
            if (sameId != null) {
                faults.add(sameId + " and " + row.name() + " share the id " + row.id());
            }
            if (row.translationKey().isBlank()) {
                faults.add(row.name() + " has a blank translation key");
                continue;
            }
            String sameKey = namesByKey.putIfAbsent(row.translationKey(), row.name());
            if (sameKey != null) {
                faults.add(
                        sameKey + " and " + row.name() + " share the key " + row.translationKey());
            }
        }
        throwFaults(faults);
    }

    /**
     * Checks that each constant has a brain activity of its own. The common setup calls it, after
     * the registries.
     *
     * @throws IllegalStateException if a constant has no activity or if two constants share one;
     *     the message names the constants
     */
    public static void checkActivities() {
        Map<Activity, DinoActivity> owners = new HashMap<>();
        List<String> faults = new ArrayList<>();
        for (DinoActivity constant : ALL) {
            Activity activity = constant.registered.get();
            if (activity == null) {
                faults.add(constant.name() + " has no activity in the registry");
                continue;
            }
            DinoActivity owner = owners.putIfAbsent(activity, constant);
            if (owner != null) {
                faults.add(
                        owner.name()
                                + " and "
                                + constant.name()
                                + " share the activity "
                                + activity.getName());
            }
        }
        throwFaults(faults);
    }

    private static void throwFaults(List<String> faults) {
        if (!faults.isEmpty()) {
            throw new IllegalStateException(
                    "The ladder of the dinosaur activities is wrong: " + String.join("; ", faults));
        }
    }

    /**
     * One row of the table, as {@link #checkTable(List)} reads it.
     *
     * @param name the name of the constant
     * @param id the id that goes over the network
     * @param translationKey the key of the name that the Debug Stick shows
     */
    record Row(String name, int id, String translationKey) {}
}
