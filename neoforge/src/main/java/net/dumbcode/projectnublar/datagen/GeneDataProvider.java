package net.dumbcode.projectnublar.datagen;

import net.dumbcode.projectnublar.api.dinosaur.AnimalVariants;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.client.color.ColorLerper;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.neoforged.neoforge.common.data.JsonCodecProvider;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;


/**
 * Datagen for the {@code gene_data} datapack files: one entry per vanilla donor animal with its
 * gene values and per-variant layer colors.
 *
 * <p>A gene value is a percent delta from the column "Current table (wins)" of the donor catalogue
 * ({@code docs/ai-behaviour-genetics-reconciliation.md}): +75 is "plus 75 %", and a donor with no
 * value for a gene gives nothing. "Group size" sets {@code social}.
 * Scent and vision values have no gene in Beta and are left out. The values are tuned in playtest.
 * The agility values are not in the catalogue: they are the lead's donor values of D757.
 *
 * <p>A coat has the name of the vanilla variant without its namespace; {@code base} is the coat of
 * an animal with no variant. No source gives the colours of the cat, cow, pig, chicken, frog,
 * axolotl and llama variants: they are measured in the variant's 26.2 texture
 * ({@code textures/entity/<animal>/<animal>_<variant>.png}) and tuned in playtest. The first colour
 * is the most common opaque one. The second is the most common one that is clearly another colour
 * (60 or more apart in RGB) on 5 % or more of the opaque pixels; a coat with none has one colour.
 * The chest on the llama's texture does not count.
 *
 * <p>The {@code base} colours of the armadillo, camel, glow squid, goat, nautilus, sniffer and
 * villager are measured in the animal's 26.2 texture, which each row names: the most common opaque
 * colour, then the most common one that differs from it by more than 30 in a channel. The sniffer
 * and the villager break the rule of the second colour; each row says why.
 *
 * <p>Note: the provider intentionally writes into the {@code minecraft} namespace (frozen
 * contract - {@code GeneDataReloadListener} resolves file names as entity ids).
 *
 * <p>TODO(DEAD): entries for most hostile/utility mobs (blaze, creeper, zombies, golems,
 * illagers, end mobs, etc.) were commented out in the original and have been removed;
 * those entities simply have no gene data.
 */
public class GeneDataProvider extends JsonCodecProvider<GeneData> {
    /** The brightness of a wool coat's second colour against its first. */
    private static final float DARKER_WOOL = 0.75F;

    public GeneDataProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, PackOutput.Target.DATA_PACK, "gene_data", GeneData.CODEC, registries, "minecraft");
    }

    /** Writes every entry of {@link #getGeneData()} to {@code data/<namespace>/gene_data/<path>.json}. */
    @Override
    protected void gather() {
        getGeneData().forEach(this::unconditional);
    }

    /** The gene data of every vanilla entity that has any, keyed by entity type id. */
    public static Map<Identifier, GeneData> getGeneData() {
        Map<Identifier, GeneData> geneData = new HashMap<>();
        geneData.put(loc(EntityTypes.AXOLOTL), new GeneData(Map.of(
                GeneInit.HEALTH_REGEN.get(), 55d,
                GeneInit.TAMABILITY.get(), 15d,
                GeneInit.AGGRESSION.get(), 15d,
                GeneInit.SIZE.get(), -35d
        ), Map.of(
                "base", List.of(),
                "lucy", List.of(0xFBC1E3, 0xC8629E),
                "wild", List.of(0xA27A56, 0x604C3B),
                "gold", List.of(0xFFD11B, 0xD69A1F),
                "cyan", List.of(0xE2EEFF, 0x8FBFF3),
                "blue", List.of(0xAFB2FF, 0x6874EC)
        )));
        geneData.put(loc(EntityTypes.BAT), new GeneData(Map.of(
                GeneInit.SIZE.get(), -25d,
                GeneInit.NOCTURNAL.get(), 25d
        ), Map.of("base", List.of(0x1C1912))));
        geneData.put(loc(EntityTypes.BEE), new GeneData(Map.of(
                GeneInit.SPEED.get(), 30d,
                GeneInit.SIZE.get(), -50d,
                GeneInit.HEALTH.get(), -30d
        ), Map.of("base", List.of(0xE6C15E, 0x5A3023))));
        geneData.put(loc(EntityTypes.CAT), new GeneData(Map.of(
                GeneInit.INTELLIGENCE.get(), 50d,
                GeneInit.TAMABILITY.get(), 45d,
                GeneInit.SIZE.get(), -60d,
                GeneInit.STRESS_TOLERANCE.get(), 30d,
                GeneInit.AGILITY.get(), 20d
        ), catCoats()));

        geneData.put(loc(EntityTypes.CAVE_SPIDER), new GeneData(Map.of(
                GeneInit.SIZE.get(), -50d
        ), Map.of("base", List.of(0x153833))));
        geneData.put(loc(EntityTypes.CHICKEN), new GeneData(Map.of(
                GeneInit.INTELLIGENCE.get(), -50d
        ), Map.of(
                "base", List.of(0xB2B2B2, 0xD40409),
                "temperate", List.of(0xD3D3D3, 0xFFFFFF),
                "warm", List.of(0xF3AC60, 0xFFDD95),
                "cold", List.of(0x81768A, 0x524D60)
        )));
        geneData.put(loc(EntityTypes.COD),
                new GeneData(fish(), Map.of("base", List.of(0xAF9878, 0x775B49))));
        geneData.put(loc(EntityTypes.COW), new GeneData(Map.of(
                GeneInit.SOCIAL.get(), 50d
        ), Map.of(
                "base", List.of(),
                "temperate", List.of(0x443626, 0xB3B3B3),
                "warm", List.of(0x7B311F, 0xD19985),
                "cold", List.of(0xC77A48, 0x884A30)
        )));
        geneData.put(loc(EntityTypes.DOLPHIN), new GeneData(Map.of(
                GeneInit.UNDERWATER_CAPACITY.get(), 75d,
                GeneInit.SPEED.get(), 35d,
                GeneInit.INTELLIGENCE.get(), 75d,
                GeneInit.SOCIAL.get(), 20d
        ), Map.of("base", List.of(0x73737D))));
        geneData.put(loc(EntityTypes.DONKEY), new GeneData(Map.of(
                GeneInit.SPEED.get(), -20d,
                GeneInit.STRENGTH.get(), 25d,
                GeneInit.INTELLIGENCE.get(), 25d
        ), Map.of("base", List.of(0x8A7666))));
        geneData.put(loc(EntityTypes.FOX), new GeneData(Map.of(
                GeneInit.SPEED.get(), 70d,
                GeneInit.INTELLIGENCE.get(), 30d
        ), Map.of("base", List.of(0xB2B2B2, 0xE37C21))));
        // assets/minecraft/textures/entity/squid/glow_squid.png
        geneData.put(loc(EntityTypes.GLOW_SQUID), new GeneData(Map.of(
                GeneInit.HEALTH_REGEN.get(), 30d,
                GeneInit.UNDERWATER_CAPACITY.get(), 50d,
                GeneInit.HEALTH.get(), -30d
        ), Map.of("base", List.of(0x095656, 0x32A1A1))));
        // assets/minecraft/textures/entity/goat/goat.png
        geneData.put(loc(EntityTypes.GOAT), new GeneData(Map.of(
                GeneInit.SOCIAL.get(), 25d,
                GeneInit.INTELLIGENCE.get(), 25d,
                GeneInit.STRENGTH.get(), 16d,
                GeneInit.SPEED.get(), 10d
        ), Map.of("base", List.of(0xFAFAFA, 0xDBD5C2))));
        geneData.put(loc(EntityTypes.HOGLIN), new GeneData(Map.of(
                GeneInit.HEAT_RESISTANCE.get(), 55d,
                GeneInit.STRENGTH.get(), 50d,
                GeneInit.SIZE.get(), 75d,
                GeneInit.AGGRESSION.get(), 87d,
                GeneInit.TAMABILITY.get(), -75d,
                GeneInit.DEFENSE.get(), 30d
        ), Map.of("base", List.of(0x8B6046))));
        geneData.put(loc(EntityTypes.HORSE), new GeneData(Map.of(
                GeneInit.SPEED.get(), 15d,
                GeneInit.JUMP.get(), 30d,
                GeneInit.TAMABILITY.get(), 40d
        ), Map.of(
                "white", List.of(0xB2B2B2),
                "creamy", List.of(0x926633),
                "chestnut", List.of(0x8A461B),
                "brown", List.of(0x53250D),
                "black", List.of(0x24252D),
                "gray", List.of(0x5F5F5F),
                "dark_brown", List.of(0x2F1A0F)
        )));
        geneData.put(loc(EntityTypes.LLAMA), new GeneData(Map.of(
                GeneInit.STOMACH_CAPACITY.get(), 30d,
                GeneInit.DEFENSE.get(), 25d,
                GeneInit.TAMABILITY.get(), 25d
        ), Map.of(
                "base", List.of(0xB2B2B2),
                "creamy", List.of(0xF5E2B8),
                "white", List.of(0xF4F4EB, 0xC8C8C8),
                "brown", List.of(0x774D1C),
                "gray", List.of(0xE6E6D5, 0xACAAA4)
        )));
        geneData.put(loc(EntityTypes.MOOSHROOM), new GeneData(Map.of(
                GeneInit.IMMUNITY.get(), 50d
        ), Map.of(
                "brown", List.of(0xB68767, 0xB0B0B0),
                "red", List.of(0xA41012, 0xB0B0B0)
        )));
        geneData.put(loc(EntityTypes.MULE), new GeneData(Map.of(
                GeneInit.SPEED.get(), -20d,
                GeneInit.FERTILITY.get(), -40d,
                GeneInit.INTELLIGENCE.get(), 20d,
                GeneInit.TAMABILITY.get(), 30d
        ), Map.of("base", List.of(0x502C1A))));
        geneData.put(loc(EntityTypes.OCELOT), new GeneData(Map.of(
                GeneInit.SPEED.get(), 50d,
                GeneInit.TAMABILITY.get(), -35d,
                GeneInit.SIZE.get(), -60d,
                GeneInit.AGILITY.get(), 30d
        ), Map.of("base", List.of(0xFDD976, 0x8C5329))));
        geneData.put(loc(EntityTypes.PANDA), new GeneData(Map.of(
                GeneInit.SPEED.get(), 10d,
                GeneInit.STOMACH_CAPACITY.get(), 75d,
                GeneInit.STRENGTH.get(), 25d,
                GeneInit.DEFENSE.get(), -50d,
                GeneInit.EAT_RATE.get(), -10d,
                GeneInit.FERTILITY.get(), -25d
        ), Map.of("base", List.of(0xB2B2B2, 0x222222))));
        geneData.put(loc(EntityTypes.PARROT), new GeneData(Map.of(
                GeneInit.INTELLIGENCE.get(), 25d,
                GeneInit.TAMABILITY.get(), 30d
        ), Map.of(
                "red_blue", List.of(0xEB0100, 0xE8C100),
                "blue", List.of(0x112DEC, 0xE8C100),
                "green", List.of(0x9CDA00),
                "yellow_blue", List.of(0x12CCFD, 0xE8C100),
                "gray", List.of(0xAFAFAF, 0xE8C100)
        )));
        geneData.put(loc(EntityTypes.PIG), new GeneData(Map.of(
                GeneInit.IMMUNITY.get(), 25d,
                GeneInit.DEFENSE.get(), 20d
        ), Map.of(
                "base", List.of(0xB2B2B2),
                "temperate", List.of(0xE6918B, 0xC6615A),
                "warm", List.of(0xCE7439, 0x893B34),
                "cold", List.of(0xBF8C6D, 0xE6CB95)
        )));
        geneData.put(loc(EntityTypes.POLAR_BEAR), new GeneData(Map.of(
                GeneInit.SIZE.get(), 50d,
                GeneInit.SPEED.get(), 20d,
                GeneInit.HEALTH.get(), 35d,
                GeneInit.STRENGTH.get(), 50d,
                GeneInit.DEFENSE.get(), 75d,
                GeneInit.AGGRESSION.get(), 45d
        ), Map.of("base", List.of(0xB2B2B2))));
        geneData.put(loc(EntityTypes.PUFFERFISH),
                new GeneData(fish(), Map.of("base", List.of(0xC2B091, 0xE3970B))));
        geneData.put(loc(EntityTypes.RABBIT), new GeneData(Map.of(
                GeneInit.SPEED.get(), 50d,
                GeneInit.SIZE.get(), -75d,
                GeneInit.AGILITY.get(), 20d
        ), Map.of(
                "brown", List.of(0x826F58),
                "white", List.of(0xB2B2B2),
                "black", List.of(0x131313),
                "white_splotched", List.of(0xB2B2B2, 0x131313),
                "gold", List.of(0xF9EAAF),
                "salt", List.of(0x7F6D58),
                "evil", List.of(0xB2B2B2)
        )));
        geneData.put(loc(EntityTypes.SALMON),
                new GeneData(fish(), Map.of("base", List.of(0xA83A38, 0x4C6E52))));
        geneData.put(loc(EntityTypes.SHEEP), new GeneData(Map.of(
                GeneInit.INTELLIGENCE.get(), -25d,
                GeneInit.SOCIAL.get(), 50d,
                GeneInit.STRESS_TOLERANCE.get(), 20d
        ), sheepCoats()));
        // The lead set these percent changes (guess G3: the Bee's size and speed); the donor
        // catalogue has no Silverfish row. Stone grey is the most common opaque colour in the 26.2
        // client texture assets/minecraft/textures/entity/silverfish/silverfish.png.
        geneData.put(loc(EntityTypes.SILVERFISH), new GeneData(Map.of(
                GeneInit.SIZE.get(), -50d,
                GeneInit.SPEED.get(), 30d
        ), Map.of("base", List.of(0x7F7F7F))));
        geneData.put(loc(EntityTypes.SPIDER), new GeneData(Map.of(
                GeneInit.NOCTURNAL.get(), 75d
        ), Map.of("base", List.of(0x4E443C))));
        geneData.put(loc(EntityTypes.SQUID), new GeneData(Map.of(
                GeneInit.UNDERWATER_CAPACITY.get(), 50d,
                GeneInit.HEALTH.get(), -30d,
                GeneInit.HEALTH_REGEN.get(), 25d
        ), Map.of("base", List.of(0x132737, 0x536B7F))));
        geneData.put(loc(EntityTypes.TROPICAL_FISH), new GeneData(fish(), Map.ofEntries(
                Map.entry(DyeColor.BLACK.getName(), List.of(DyeColor.BLACK.getFireworkColor())),
                Map.entry(DyeColor.BLUE.getName(), List.of(DyeColor.BLUE.getFireworkColor())),
                Map.entry(DyeColor.BROWN.getName(), List.of(DyeColor.BROWN.getFireworkColor())),
                Map.entry(DyeColor.CYAN.getName(), List.of(DyeColor.CYAN.getFireworkColor())),
                Map.entry(DyeColor.GRAY.getName(), List.of(DyeColor.GRAY.getFireworkColor())),
                Map.entry(DyeColor.GREEN.getName(), List.of(DyeColor.GREEN.getFireworkColor())),
                Map.entry(DyeColor.LIGHT_BLUE.getName(), List.of(DyeColor.LIGHT_BLUE.getFireworkColor())),
                Map.entry(DyeColor.LIGHT_GRAY.getName(), List.of(DyeColor.LIGHT_GRAY.getFireworkColor())),
                Map.entry(DyeColor.LIME.getName(), List.of(DyeColor.LIME.getFireworkColor())),
                Map.entry(DyeColor.MAGENTA.getName(), List.of(DyeColor.MAGENTA.getFireworkColor())),
                Map.entry(DyeColor.ORANGE.getName(), List.of(DyeColor.ORANGE.getFireworkColor())),
                Map.entry(DyeColor.PINK.getName(), List.of(DyeColor.PINK.getFireworkColor())),
                Map.entry(DyeColor.PURPLE.getName(), List.of(DyeColor.PURPLE.getFireworkColor())),
                Map.entry(DyeColor.RED.getName(), List.of(DyeColor.RED.getFireworkColor())),
                Map.entry(DyeColor.WHITE.getName(), List.of(DyeColor.WHITE.getFireworkColor())),
                Map.entry(DyeColor.YELLOW.getName(), List.of(DyeColor.YELLOW.getFireworkColor()))
        )));
        geneData.put(loc(EntityTypes.TURTLE), new GeneData(Map.of(
                GeneInit.UNDERWATER_CAPACITY.get(), 125d,
                GeneInit.HEALTH.get(), 75d,
                GeneInit.IMMUNITY.get(), 125d,
                GeneInit.SPEED.get(), -50d,
                GeneInit.DEFENSE.get(), 50d,
                GeneInit.AGILITY.get(), -30d
        ), Map.of("base", List.of(0xBFB37F, 0x28340A))));
        geneData.put(loc(EntityTypes.WOLF), new GeneData(Map.of(
                GeneInit.INTELLIGENCE.get(), 75d,
                GeneInit.TAMABILITY.get(), 100d,
                GeneInit.SPEED.get(), 25d,
                GeneInit.SOCIAL.get(), 75d
        ), wolfCoats()));
        addNewDonors(geneData);
        return geneData;
    }

    /**
     * The donors that F1.5 adds. The frog's colours come from its variants' textures, the others'
     * from the one texture that the row names; the villager has no gene value.
     */
    private static void addNewDonors(Map<Identifier, GeneData> geneData) {
        // assets/minecraft/textures/entity/armadillo/armadillo.png
        geneData.put(loc(EntityTypes.ARMADILLO), new GeneData(Map.of(
                GeneInit.IMMUNITY.get(), 15d,
                GeneInit.DEFENSE.get(), 55d,
                GeneInit.GESTATION_TIME.get(), 40d
        ), Map.of("base", List.of(0x824848, 0xB67B76))));
        // assets/minecraft/textures/entity/camel/camel.png
        geneData.put(loc(EntityTypes.CAMEL), new GeneData(Map.of(
                GeneInit.THIRST.get(), -30d,
                GeneInit.STOMACH_CAPACITY.get(), -25d,
                GeneInit.ENERGY.get(), 35d,
                GeneInit.HEALTH.get(), 25d
        ), Map.of("base", List.of(0xCB9337, 0xF5BA5D))));
        geneData.put(loc(EntityTypes.FROG), new GeneData(Map.of(
                GeneInit.JUMP.get(), 43d,
                GeneInit.FERTILITY.get(), 25d,
                GeneInit.UNDERWATER_CAPACITY.get(), 15d
        ), Map.of(
                "base", List.of(),
                "temperate", List.of(0xAB623D, 0xE58857),
                "warm", List.of(0xBCB9A2, 0x91917F),
                "cold", List.of(0x496B1E, 0xBEAD6A)
        )));
        // assets/minecraft/textures/entity/nautilus/nautilus.png
        geneData.put(loc(EntityTypes.NAUTILUS), new GeneData(Map.of(
                GeneInit.UNDERWATER_CAPACITY.get(), 35d,
                GeneInit.HEALTH_REGEN.get(), 25d,
                GeneInit.SPEED.get(), -5d
        ), Map.of("base", List.of(0xED634C, 0xE1D7CD))));
        // assets/minecraft/textures/entity/sniffer/sniffer.png. The second colour by the rule is
        // another dark red (0x711313), which does not look like the animal: this is the most common
        // green of its back.
        geneData.put(loc(EntityTypes.SNIFFER), new GeneData(Map.of(
                GeneInit.ENERGY.get(), -25d,
                GeneInit.SPEED.get(), -30d,
                GeneInit.HEALTH_REGEN.get(), 43d
        ), Map.of("base", List.of(0x500808, 0x2C734D))));
        // assets/minecraft/textures/entity/villager/villager.png. The second colour by the rule is
        // a grey (0x6F6D6A), because this texture has no robe: this is the brown of the robe, by
        // the same rule with the overlay villager/type/plains.png on top.
        geneData.put(loc(EntityTypes.VILLAGER),
                new GeneData(Map.of(), Map.of("base", List.of(0xBE886C, 0x71544D))));
    }

    /** The one row of cod, salmon, pufferfish and tropical fish. */
    private static Map<Genes.Gene, Double> fish() {
        return Map.of(
                GeneInit.UNDERWATER_CAPACITY.get(), 30d,
                GeneInit.SIZE.get(), -50d,
                GeneInit.HEALTH.get(), -50d);
    }

    /** The cat's coats, measured as the class comment says. */
    private static Map<String, List<Integer>> catCoats() {
        return Map.ofEntries(
                Map.entry("base", List.of()),
                Map.entry("tabby", List.of(0x74563E, 0xE9D9C2)),
                Map.entry("black", List.of(0x1C1827, 0xEAEAEA)),
                Map.entry("red", List.of(0xEAA939, 0xEAEAEA)),
                Map.entry("siamese", List.of(0xE9DCC7, 0x312720)),
                Map.entry("british_shorthair", List.of(0x999D9B)),
                Map.entry("calico", List.of(0xDCDEDE, 0xDB9C3E)),
                Map.entry("persian", List.of(0xFFE0B2, 0xD0A46E)),
                Map.entry("ragdoll", List.of(0xDAD6D2, 0xAB9E94)),
                Map.entry("white", List.of(0xFDF9FB, 0xD3D3D3)),
                Map.entry("jellie", List.of(0x4B4A4A, 0xD7D7D7)),
                Map.entry("all_black", List.of(0x161524)));
    }

    /**
     * The sheep's {@code base} colours, and one coat per natural wool colour: the colour that
     * vanilla draws the wool in, then that colour 25 % darker.
     */
    private static Map<String, List<Integer>> sheepCoats() {
        List<DyeColor> dyes = AnimalVariants.NATURAL_WOOL;
        Map<String, List<Integer>> coats = HashMap.newHashMap(dyes.size() + 1);
        coats.put("base", List.of(0xB4947D, 0xB2B2B2));
        for (DyeColor dye : dyes) {
            int wool = ARGB.transparent(ColorLerper.Type.SHEEP.getColor(dye));
            coats.put(dye.getName(), List.of(wool, ARGB.scaleRGB(wool, DARKER_WOOL)));
        }
        return coats;
    }

    /**
     * The wolf's {@code base} colour, and one palette per vanilla variant: the most common opaque
     * colour of the variant's 26.2 texture ({@code textures/entity/wolf/wolf_<variant>.png};
     * Pale is {@code wolf.png}). Compare Black with Spotted and Pale with Snowy. If both OKLab
     * lightness and chroma differ by less than 12 on a scale of 100, use the most common opaque
     * colour of the second texture that differs from the first by at least 12 in either value.
     */
    private static Map<String, List<Integer>> wolfCoats() {
        return Map.of(
                "base", List.of(0xB2B2B2),
                "ashen", List.of(0x948B93),
                "black", List.of(0x39363C),
                "chestnut", List.of(0xE1C0AE),
                "pale", List.of(0xD3CFCF),
                "rusty", List.of(0x6B4234),
                "snowy", List.of(0xFFFFFA),
                "spotted", List.of(0xB0672B),
                "striped", List.of(0xBFA779),
                "woods", List.of(0x493B2A));
    }

    /** The entity type's registry id, for example {@code minecraft:bat}. */
    public static Identifier loc(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type);
    }
}
