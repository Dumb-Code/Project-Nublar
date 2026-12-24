package net.dumbcode.projectnublar.gametest.vehicle;

import com.mojang.serialization.MapCodec;
import dev.architectury.registry.registries.DeferredRegister;
import java.util.Locale;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;

/**
 * Registers the GameTest functions of the vehicles and their environment type with registers of its
 * own. The NeoForge and Fabric entry points call {@link #loadClass}, not {@code
 * ProjectNublar.init}, so no class of the mod's other packages names this package.
 *
 * <p><b>To add a test</b>, write one line here, {@code test("aJeepDoesThis",
 * VehicleXyzGameTests::aJeepDoesThis)}, and one line in {@code ModGameTestProvider.VEHICLE_TESTS}
 * with the same method name. Both lines make the id with {@link #id}, so nobody writes the prefix
 * by hand, and the data run stops when one of the two lines is missing.
 */
public final class VehicleTestInit {
    /** What every test id of this package starts with, so that a run can choose these tests. */
    public static final String ID_PREFIX = "vehicle_";

    /** The test functions of the vehicles, one per GameTest body. Add one with {@link #test}. */
    public static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
            DeferredRegister.create(Constants.MODID, Registries.TEST_FUNCTION);

    private static final DeferredRegister<MapCodec<? extends TestEnvironmentDefinition<?>>>
            ENVIRONMENT_TYPES =
                    DeferredRegister.create(
                            Constants.MODID, Registries.TEST_ENVIRONMENT_DEFINITION_TYPE);

    static {
        ENVIRONMENT_TYPES.register("slow_vehicles", () -> SlowVehiclesEnvironment.CODEC);

        // The types, the sections, the save and the rig (Task 4).
        test(
                "aSummonedJeepHasEightSectionsAndATruckFourteenEachIndexOnce",
                VehicleBaseGameTests::aSummonedJeepHasEightSectionsAndATruckFourteenEachIndexOnce);
        test(
                "theSectionsGoWhenTheVehicleIsRemoved",
                VehicleBaseGameTests::theSectionsGoWhenTheVehicleIsRemoved);
        test(
                "aTruckAcrossTwoChunksLosesAndGetsBackItsSectionsThroughAnUnloadAndAReload",
                VehicleBaseGameTests
                        ::aTruckAcrossTwoChunksLosesAndGetsBackItsSectionsThroughAnUnloadAndAReload);
        test(
                "aHalfBuiltTruckKeepsItsSectionsToo",
                VehicleBaseGameTests::aHalfBuiltTruckKeepsItsSectionsToo);
        test(
                "aVehicleKeepsPartsPartOrderVariationAndDyeThroughASave",
                VehicleBaseGameTests::aVehicleKeepsPartsPartOrderVariationAndDyeThroughASave);
        test(
                "aVehicleWithABrokenSaveLoadsWithStartValues",
                VehicleBaseGameTests::aVehicleWithABrokenSaveLoadsWithStartValues);
        test(
                "aVehicleNeverLeavesWithItsOnlyRider",
                VehicleBaseGameTests::aVehicleNeverLeavesWithItsOnlyRider);
        test(
                "aRiderWithNoSeatGetsHisSavedSeatElseTheFirstFreeOne",
                VehicleBaseGameTests::aRiderWithNoSeatGetsHisSavedSeatElseTheFirstFreeOne);
        test(
                "aCowDoesNotBoardAndDoesNotShoveAVehicle",
                VehicleBaseGameTests::aCowDoesNotBoardAndDoesNotShoveAVehicle);
        test(
                "aTruckKilledByCommandDropsEachStackOnce",
                VehicleBaseGameTests::aTruckKilledByCommandDropsEachStackOnce);
        test(
                "fireCactusAndAnArrowDoNotHarmAVehicle",
                VehicleBaseGameTests::fireCactusAndAnArrowDoNotHarmAVehicle);
        test(
                "anArrowFliesThroughAVehicleAndItsSections",
                VehicleBaseGameTests::anArrowFliesThroughAVehicleAndItsSections);
        test(
                "aBlockCannotBePlacedInsideTheCabOrTheTailButAboveTheOpenDeck",
                VehicleBaseGameTests::aBlockCannotBePlacedInsideTheCabOrTheTailButAboveTheOpenDeck);
        test(
                "aWarmedHandlingCacheFollowsTheSlowEnvironmentAndIsBackAfterIt",
                VehicleBaseGameTests
                        ::aWarmedHandlingCacheFollowsTheSlowEnvironmentAndIsBackAfterIt);
        test(
                "theRigsConnectedDriverGetsAMoveAccepted",
                VehicleBaseGameTests::theRigsConnectedDriverGetsAMoveAccepted);
        test(
                "aConnectedDriverPressesThePlateThatHeDrivesOver",
                VehicleBaseGameTests::aConnectedDriverPressesThePlateThatHeDrivesOver);
        test(
                "aPlayerNearAVehicleGetsItWithItsSections",
                VehicleBaseGameTests::aPlayerNearAVehicleGetsItWithItsSections);
        test(
                "anActionOfASpectatorOrOfAPlayerOutsideDoesNothing",
                VehicleBaseGameTests::anActionOfASpectatorOrOfAPlayerOutsideDoesNothing);
    }

    private VehicleTestInit() {
        throw new AssertionError("No instances");
    }

    /**
     * Hands the test functions and the environment type to the loader's registries; the NeoForge
     * and Fabric entry points call it once, after {@code VehicleInit.loadClass()}.
     */
    public static void loadClass() {
        ENVIRONMENT_TYPES.register();
        TEST_FUNCTIONS.register();
    }

    /**
     * Returns the test id of a GameTest method: the prefix, then the name in lower case.
     *
     * @param methodName the name of the method, as it stands in the code
     */
    public static String id(String methodName) {
        return ID_PREFIX + methodName.toLowerCase(Locale.ROOT);
    }

    private static void test(String methodName, Consumer<GameTestHelper> body) {
        TEST_FUNCTIONS.register(id(methodName), () -> body);
    }
}
