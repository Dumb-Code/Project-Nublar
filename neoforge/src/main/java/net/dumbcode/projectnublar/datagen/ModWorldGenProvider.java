package net.dumbcode.projectnublar.datagen;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.registry.FeatureInit;
import net.dumbcode.projectnublar.worldgen.FossilConfiguration;
import net.dumbcode.projectnublar.worldgen.FossilForm;
import net.dumbcode.projectnublar.worldgen.placement.ConfigSwitchPlacement;
import net.dumbcode.projectnublar.worldgen.placement.FossilColumnPlacement;
import net.dumbcode.projectnublar.worldgen.placement.FossilCountPlacement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/** Generates the fossil and amber features and adds them to overworld underground ores. */
public class ModWorldGenProvider extends DatapackBuiltinEntriesProvider {

    private static final RegistrySetBuilder BUILDER = new RegistrySetBuilder()
            .add(NeoForgeRegistries.Keys.BIOME_MODIFIERS, ModWorldGenProvider::biomeModifiers)
            .add(Registries.CONFIGURED_FEATURE, ModWorldGenProvider::configuredFeature)
            .add(Registries.PLACED_FEATURE, ModWorldGenProvider::placedFeatures);

    private static final String AMBER_ORE = "amber_ore";

    /** Creates the worldgen registry provider. */
    public ModWorldGenProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, BUILDER, Set.of(Constants.MODID));
    }

    private static void configuredFeature(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        for (FossilForm form : FossilForm.values()) {
            context.register(configuredKey(form.configKey()), new ConfiguredFeature<>(
                    FeatureInit.FOSSIL_FEATURE.get(), new FossilConfiguration(form, 0)));
        }
        context.register(configuredKey(AMBER_ORE), new ConfiguredFeature<>(
                FeatureInit.AMBER_ORE.get(), NoneFeatureConfiguration.INSTANCE));
    }

    private static void placedFeatures(BootstrapContext<PlacedFeature> context) {
        for (FossilForm form : FossilForm.values()) {
            place(context, form.configKey(), NublarConfig.FOSSIL_ORE_SWITCH,
                    new FossilCountPlacement(form.configKey(), true));
        }
        place(context, AMBER_ORE, NublarConfig.AMBER_ORE_SWITCH,
                new FossilCountPlacement("amber", false));
    }

    private static void place(BootstrapContext<PlacedFeature> context, String name,
                              String switchName, FossilCountPlacement count) {
        context.register(placedKey(name), new PlacedFeature(
                context.lookup(Registries.CONFIGURED_FEATURE).getOrThrow(configuredKey(name)),
                List.of(ConfigSwitchPlacement.of(switchName), count, InSquarePlacement.spread(),
                        FossilColumnPlacement.INSTANCE, BiomeFilter.biome())));
    }

    private static void biomeModifiers(BootstrapContext<BiomeModifier> context) {
        for (FossilForm form : FossilForm.values()) {
            addToOverworld(context, form.configKey());
        }
        addToOverworld(context, AMBER_ORE);
    }

    private static void addToOverworld(BootstrapContext<BiomeModifier> context, String name) {
        context.register(ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
                Constants.modLoc(name)), new BiomeModifiers.AddFeaturesBiomeModifier(
                context.lookup(Registries.BIOME).getOrThrow(BiomeTags.IS_OVERWORLD),
                HolderSet.direct(context.lookup(Registries.PLACED_FEATURE).getOrThrow(placedKey(name))),
                GenerationStep.Decoration.UNDERGROUND_ORES));
    }

    private static ResourceKey<ConfiguredFeature<?, ?>> configuredKey(String name) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE, Constants.modLoc(name));
    }

    private static ResourceKey<PlacedFeature> placedKey(String name) {
        return ResourceKey.create(Registries.PLACED_FEATURE, Constants.modLoc(name + "_placed"));
    }
}
