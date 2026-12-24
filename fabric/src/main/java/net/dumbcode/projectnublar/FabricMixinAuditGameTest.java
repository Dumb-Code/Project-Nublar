package net.dumbcode.projectnublar;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTestHelper;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.Mixins;

/**
 * Checks on Fabric that each mixin of the {@code mixins} list in {@code
 * projectnublar.fabric.mixins.json} is in the class that it changes. A hook that no longer fits
 * after an update of the game fails here, and not when a player first meets the feature.
 *
 * <p>The GameTest run is a server, so the test covers only the {@code mixins} list ({@code
 * EntityTypeTrackingMixin}, {@code ItemEntityMixin}, {@code VehicleDismountMixin}, {@code
 * VehicleItemPickupMixin}, {@code VehicleMovePacketMixin}, {@code VehicleStabMixin}), not the
 * {@code client} list ({@code AbstractClientPlayerMixin}, {@code AvatarRendererMixin}, {@code
 * CameraMixin}, {@code ClientLanguageMixin}, {@code ClientPacketListenerMixin}, {@code HudMixin},
 * {@code HumanoidModelMixin}, {@code InventoryScreenMixin}, {@code ItemInHandRendererMixin}, {@code
 * LivingEntityRendererMixin}, {@code MinecraftMixin}, {@code SectionCompileCountMixin}). A wrong
 * client hook shows at the first start of a client.
 */
final class FabricMixinAuditGameTest {
    /** The mixin config of this loader, at the root of the mod's own files. */
    private static final String CONFIG = "/projectnublar.fabric.mixins.json";

    private FabricMixinAuditGameTest() {
        throw new AssertionError("No instances");
    }

    /**
     * Loads each class that a mixin changes and that is not loaded yet, then looks for each mixin
     * of the list. {@code ProjectNublarFabric} registers it.
     *
     * <p>The audit covers the mixins of all mods. It throws, with the name of the class, for a hook
     * that finds no place, but it only logs a class that it cannot find, so the second check is
     * needed.
     */
    static void everyMixinIsApplied(GameTestHelper helper) {
        MixinEnvironment.getCurrentEnvironment().audit();

        JsonObject config = readConfig();
        JsonArray mixins = config.getAsJsonArray("mixins");
        helper.assertTrue(
                mixins != null && !mixins.isEmpty(), CONFIG + " has no mixin for a server");
        String packagePrefix = config.get("package").getAsString() + ".";
        List<String> notApplied = new ArrayList<>();
        for (JsonElement mixin : mixins) {
            String name = packagePrefix + mixin.getAsString();
            // Mixin files an applied mixin under the mixin's own class, not under its target, and
            // Mixins.getConfigs() is empty once the game runs, so the list comes from the file.
            if (Mixins.getMixinsForClass(name).isEmpty()) {
                notApplied.add(name);
            }
        }
        helper.assertTrue(notApplied.isEmpty(), "mixins that are not applied: " + notApplied);
        helper.succeed();
    }

    private static JsonObject readConfig() {
        try (InputStream stream = FabricMixinAuditGameTest.class.getResourceAsStream(CONFIG)) {
            if (stream == null) {
                throw new IllegalStateException("The mixin config " + CONFIG + " is missing");
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the mixin config " + CONFIG, e);
        }
    }
}
