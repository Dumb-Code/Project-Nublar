package net.dumbcode.projectnublar.client.printer;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.machine.MachineDyeTint;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/** The body dyes that need another light colour, shared by the block and the renderer. */
enum EggPrinterShades {
    ORIGINAL,
    LIGHT_ORANGE("light_orange", Set.of(DyeColor.RED)),
    DARK_AMBER("dark_amber", Set.of(DyeColor.YELLOW)),
    BRIGHT_GREEN("bright_green", Set.of(DyeColor.GREEN)),
    ROYAL_BLUE("royal_blue", Set.of(DyeColor.LIGHT_BLUE, DyeColor.CYAN));

    private static final Map<DyeColor, EggPrinterShades> BY_BODY = index();

    private final Set<DyeColor> dyes;
    private final List<Identifier> lit;
    private final List<Identifier> unlit;
    private final Identifier glow;

    EggPrinterShades() {
        dyes = Set.of();
        lit = List.of();
        unlit = List.of();
        glow = Constants.modLoc("textures/block/egg_printer_glow.png");
    }

    EggPrinterShades(String name, Set<DyeColor> dyes) {
        this.dyes = Set.copyOf(dyes);
        String overlay = "textures/block/egg_printer_shade_" + name;
        lit = List.of(Constants.modLoc(overlay + ".png"));
        unlit = List.of(Constants.modLoc(overlay + "_dark.png"));
        glow = Constants.modLoc("textures/block/egg_printer_glow_" + name + ".png");
    }

    private static Map<DyeColor, EggPrinterShades> index() {
        var result = new EnumMap<DyeColor, EggPrinterShades>(DyeColor.class);
        for (var shade : values()) {
            for (DyeColor dye : shade.dyes) {
                result.put(dye, shade);
            }
        }
        return Map.copyOf(result);
    }

    static EggPrinterShades forBody(@Nullable DyeColor bodyDye) {
        return bodyDye == null ? ORIGINAL : BY_BODY.getOrDefault(bodyDye, ORIGINAL);
    }

    static List<Identifier> overlays(@Nullable DyeColor bodyDye, boolean dark) {
        EggPrinterShades shade = forBody(bodyDye);
        return dark ? shade.unlit : shade.lit;
    }

    static Identifier glowMask(@Nullable DyeColor bodyDye) {
        return forBody(bodyDye).glow;
    }

    MachineDyeTint tint(MachineDyeCache cache) {
        return MachineDyeTint.shade(cache, dyes);
    }
}
