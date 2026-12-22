package net.dumbcode.projectnublar.gametest;

import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.resources.Identifier;

/**
 * Whether a carnivore may hunt each vanilla living entity type, written down for the test of the
 * rule ({@code CarnivoreDinosaur.isPreyKind}). A new game version needs a line for each living type
 * that it adds.
 */
final class PreyKindTable {
    private static final String LINES =
            """
            allay prey
            armadillo prey
            armor_stand never
            axolotl prey
            bat prey
            bee prey
            blaze never
            bogged never
            breeze never
            camel prey
            camel_husk prey
            cat prey
            cave_spider never
            chicken prey
            cod prey
            copper_golem never
            cow prey
            creaking never
            creeper never
            dolphin prey
            donkey prey
            drowned never
            elder_guardian never
            ender_dragon never
            enderman never
            endermite never
            evoker never
            fox prey
            frog prey
            ghast never
            giant never
            glow_squid prey
            goat prey
            guardian never
            happy_ghast prey
            hoglin never
            horse prey
            husk never
            illusioner never
            iron_golem never
            llama prey
            magma_cube never
            mannequin prey
            mooshroom prey
            mule prey
            nautilus prey
            ocelot prey
            panda prey
            parched never
            parrot prey
            phantom never
            pig prey
            piglin never
            piglin_brute never
            pillager never
            player prey
            polar_bear prey
            pufferfish prey
            rabbit prey
            ravager never
            salmon prey
            sheep prey
            shulker never
            silverfish never
            skeleton never
            skeleton_horse prey
            slime never
            sniffer prey
            snow_golem never
            spider never
            squid prey
            stray never
            strider prey
            sulfur_cube prey
            tadpole prey
            trader_llama prey
            tropical_fish prey
            turtle prey
            vex never
            villager prey
            vindicator never
            wandering_trader prey
            warden never
            witch never
            wither never
            wither_skeleton never
            wolf prey
            zoglin never
            zombie never
            zombie_horse prey
            zombie_nautilus prey
            zombie_villager never
            zombified_piglin never
            """;

    /** Vanilla type to whether it is possible prey. */
    static final Map<Identifier, Boolean> IS_PREY =
            LINES.lines()
                    .map(line -> line.split(" "))
                    .collect(
                            Collectors.toUnmodifiableMap(
                                    words -> Identifier.withDefaultNamespace(words[0]),
                                    words -> isPrey(words[1])));

    private PreyKindTable() {
        throw new AssertionError("No PreyKindTable instances");
    }

    private static boolean isPrey(String kind) {
        return switch (kind) {
            case "prey" -> true;
            case "never" -> false;
            default -> throw new IllegalArgumentException("Neither prey nor never: " + kind);
        };
    }
}
