package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.loading.definition.geometry.Geometry;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The exported vehicle models bake with GeckoLib and hold every bone that the code turns or hides.
 */
class VehicleModelFilesTest {
    private static final List<String> SHARED =
            List.of(
                    "wheel_front_left",
                    "wheel_front_right",
                    "wheel_rear_left",
                    "wheel_rear_right",
                    "seats",
                    "backrest_driver",
                    "steering_wheel",
                    "wiper_left",
                    "wiper_right",
                    "speed_dial");

    @ParameterizedTest
    @ValueSource(strings = {"jeep_roll_bar", "jeep_soft_top", "jeep_open", "truck_fmtv"})
    void everyModelHoldsTheSharedBonesUnderItsBody(String name) throws IOException {
        BakedGeoModel model = bake(name);

        for (String bone : SHARED) {
            GeoBone root = model.getBone(bone).orElseThrow(() -> new AssertionError(bone));
            while (root.parent() != null) {
                root = root.parent();
            }
            assertEquals(bone.startsWith("wheel") ? bone : "body", root.name());
        }
    }

    @Test
    void theCabOfTheTruckCarriesItsDoorsWipersAndSteering() throws IOException {
        BakedGeoModel truck = bake("truck_fmtv");

        for (String bone : List.of("door_left", "door_right", "wiper_left", "steering_column")) {
            assertEquals("cab", truck.getBone(bone).orElseThrow().parent().name());
        }
        assertEquals("wiper_left", truck.getBone("wiper_blade_left").orElseThrow().parent().name());
        for (String bone :
                List.of("cab", "deck", "spare_wheel", "wheel_middle_left", "wheel_middle_right")) {
            assertTrue(truck.getBone(bone).isPresent(), bone);
        }
    }

    private static BakedGeoModel bake(String name) throws IOException {
        String path = "/assets/projectnublar/geckolib/models/entity/vehicle/" + name + ".geo.json";
        try (var stream = VehicleModelFilesTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return Geometry.GSON
                    .fromJson(
                            JsonParser.parseReader(
                                    new InputStreamReader(stream, StandardCharsets.UTF_8)),
                            Geometry.class)
                    .bake(Constants.modLoc("entity/vehicle/" + name));
        }
    }
}
