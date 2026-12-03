package net.dumbcode.projectnublar.mixin;

import java.util.Map;
import net.dumbcode.projectnublar.config.SpeciesNameTranslations;
import net.minecraft.client.resources.language.ClientLanguage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Applies the client's species name choice to each language that loads, before it freezes. A mixin,
 * because NeoForge fires no event for the language load.
 */
@Mixin(ClientLanguage.class)
abstract class ClientLanguageMixin {
    @ModifyArg(
            method = "loadFrom",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/locale/DeprecatedTranslationsInfo;"
                                            + "applyToMap(Ljava/util/Map;)V"))
    private static Map<String, String> projectnublar$chooseSpeciesNames(
            Map<String, String> translations) {
        SpeciesNameTranslations.applyClientChoice(translations);
        return translations;
    }
}
