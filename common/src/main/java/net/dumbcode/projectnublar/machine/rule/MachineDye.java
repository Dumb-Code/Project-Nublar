package net.dumbcode.projectnublar.machine.rule;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/**
 * The immutable colours of one machine. A machine without glass leaves its glass colour empty.
 *
 * @param body the dye on the housing, or null for its original paint
 * @param glass the dye on the glass, or null for clear glass
 */
public record MachineDye(@Nullable DyeColor body, @Nullable DyeColor glass) {
    /** The original appearance of both zones. */
    public static final MachineDye NONE = new MachineDye(null, null);

    /** The glass tint covers 30 percent of the colour behind it. */
    public static final int GLASS_ALPHA = 77;

    /** The saved body colour, also used at the root of a Sequencer save. */
    public static final String BODY_KEY = "dye_color";

    /** The saved glass colour. */
    public static final String GLASS_KEY = "glass_dye_color";

    /** The sync form omits each zone that has no dye. */
    public static final Codec<MachineDye> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    DyeColor.CODEC
                                            .optionalFieldOf("body")
                                            .forGetter(dye -> Optional.ofNullable(dye.body)),
                                    DyeColor.CODEC
                                            .optionalFieldOf("glass")
                                            .forGetter(dye -> Optional.ofNullable(dye.glass)))
                            .apply(
                                    instance,
                                    (body, glass) ->
                                            new MachineDye(body.orElse(null), glass.orElse(null))));

    /** The part of a machine that a click can colour. */
    public enum Zone {
        BODY,
        GLASS
    }

    /** Returns the colour of one zone, or null if that zone has no dye. */
    public @Nullable DyeColor colour(Zone zone) {
        return switch (Objects.requireNonNull(zone, "zone")) {
            case BODY -> body;
            case GLASS -> glass;
        };
    }

    /** Sets or clears one zone in a new value. An unchanged colour returns this same value. */
    public MachineDye with(Zone zone, @Nullable DyeColor colour) {
        if (colour(zone) == colour) {
            return this;
        }
        return switch (zone) {
            case BODY -> new MachineDye(colour, glass);
            case GLASS -> new MachineDye(body, colour);
        };
    }

    /** Returns true when neither zone has a dye. */
    public boolean isNone() {
        return body == null && glass == null;
    }

    /** Reads the two saved names. A missing or unknown name leaves that zone without dye. */
    public static MachineDye load(CompoundTag added) {
        Objects.requireNonNull(added, "added");
        return new MachineDye(
                DyeColor.byName(added.getStringOr(BODY_KEY, ""), null),
                DyeColor.byName(added.getStringOr(GLASS_KEY, ""), null));
    }

    /** Updates only the two colour keys and removes the key of each zone without dye. */
    public void save(CompoundTag added) {
        Objects.requireNonNull(added, "added");
        saveColour(added, BODY_KEY, body);
        saveColour(added, GLASS_KEY, glass);
    }

    private static void saveColour(CompoundTag added, String key, @Nullable DyeColor colour) {
        if (colour == null) {
            added.remove(key);
        } else {
            added.store(key, DyeColor.CODEC, colour);
        }
    }
}
