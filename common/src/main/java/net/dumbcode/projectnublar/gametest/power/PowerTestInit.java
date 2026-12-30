package net.dumbcode.projectnublar.gametest.power;

import com.mojang.serialization.MapCodec;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.Set;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Registers the GameTest-only blocks and the GameTest functions of lab power with registers of its
 * own. Like the test machine, they are registered on every server, because the test instance files
 * that name them ship in the mod's data. The consumer and the cable have no item and are in no
 * creative tab. The NeoForge and Fabric entry points call {@link #loadClass}, not {@code
 * ProjectNublar.init}, so no class of the mod's other packages names this package.
 *
 * <p>A test function's id is its method name in lower case, as in {@code GameTestInit}.
 */
public final class PowerTestInit {
    /** The GameTest-only blocks of lab power. */
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Constants.MODID, Registries.BLOCK);

    /** The block entity types of those blocks. */
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Constants.MODID, Registries.BLOCK_ENTITY_TYPE);

    /** The test functions of lab power, one per GameTest body. */
    public static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
            DeferredRegister.create(Constants.MODID, Registries.TEST_FUNCTION);

    /** The environment types of the tests of lab power. */
    public static final DeferredRegister<MapCodec<? extends TestEnvironmentDefinition<?>>>
            ENVIRONMENT_TYPES =
                    DeferredRegister.create(
                            Constants.MODID, Registries.TEST_ENVIRONMENT_DEFINITION_TYPE);

    private static final String CONSUMER_NAME = "gametest_consumer";

    /** The GameTest consumer, id {@code gametest_consumer}: a stand-in for a fence post. */
    public static final RegistrySupplier<Block> CONSUMER =
            BLOCKS.register(
                    CONSUMER_NAME,
                    () ->
                            new TestConsumerBlock(
                                    BlockBehaviour.Properties.of()
                                            .setId(BlockInit.blockKey(CONSUMER_NAME))
                                            .noLootTable()));

    /** The GameTest consumer's block entity type. */
    public static final RegistrySupplier<BlockEntityType<TestConsumerBlockEntity>>
            CONSUMER_BLOCK_ENTITY =
                    BLOCK_ENTITIES.register(
                            CONSUMER_NAME,
                            () ->
                                    new BlockEntityType<>(
                                            TestConsumerBlockEntity::new, Set.of(CONSUMER.get())));

    private static final String CABLE_NAME = "gametest_cable";

    /** The GameTest cable, id {@code gametest_cable}: a stand-in for another mod's energy cable. */
    public static final RegistrySupplier<Block> CABLE =
            BLOCKS.register(
                    CABLE_NAME,
                    () ->
                            new TestCableBlock(
                                    BlockBehaviour.Properties.of()
                                            .setId(BlockInit.blockKey(CABLE_NAME))
                                            .noLootTable()));

    /** The GameTest cable's block entity type. */
    public static final RegistrySupplier<BlockEntityType<TestCableBlockEntity>> CABLE_BLOCK_ENTITY =
            BLOCK_ENTITIES.register(
                    CABLE_NAME,
                    () -> new BlockEntityType<>(TestCableBlockEntity::new, Set.of(CABLE.get())));

    static {
        ENVIRONMENT_TYPES.register("away_replay", () -> AwayReplayTestEnvironment.CODEC);
        TEST_FUNCTIONS.register(
                "aplacedconduitjoinsthenetworknexttoit",
                () -> PowerNetworkGameTests::aPlacedConduitJoinsTheNetworkNextToIt);
        TEST_FUNCTIONS.register(
                "thelargestnetworkadoptstheothers",
                () -> PowerNetworkGameTests::theLargestNetworkAdoptsTheOthers);
        TEST_FUNCTIONS.register(
                "aremovedconduitsplitsthenetworkatthenexttick",
                () -> PowerNetworkGameTests::aRemovedConduitSplitsTheNetworkAtTheNextTick);
        TEST_FUNCTIONS.register(
                "twentyconduitsinonetickmakeonerebuild",
                () -> PowerNetworkGameTests::twentyConduitsInOneTickMakeOneRebuild);
        TEST_FUNCTIONS.register(
                "sixtyidleconduitsrunnotick",
                () -> PowerNetworkGameTests::sixtyIdleConduitsRunNoTick);
        TEST_FUNCTIONS.register(
                "amachineorageneratornexttoaconduitisonitsnetwork",
                () -> PowerNetworkGameTests::aMachineOrAGeneratorNextToAConduitIsOnItsNetwork);
        TEST_FUNCTIONS.register(
                "aconduitarmrunsintoabasicgeneratoronly",
                () -> PowerNetworkGameTests::aConduitArmRunsIntoABasicGeneratorOnly);
        TEST_FUNCTIONS.register(
                "abrokenmemberleavesitsnetwork",
                () -> PowerNetworkGameTests::aBrokenMemberLeavesItsNetwork);
        TEST_FUNCTIONS.register(
                "anetworkneverloadsachunk", () -> PowerNetworkGameTests::aNetworkNeverLoadsAChunk);
        TEST_FUNCTIONS.register(
                "afeedernexttoageneratorjoinsandleavesitsnetwork",
                () -> PowerNetworkGameTests::aFeederNextToAGeneratorJoinsAndLeavesItsNetwork);
        TEST_FUNCTIONS.register(
                "areloadedchunkrejoinsitsnetworkinonepass",
                () -> PowerNetworkGameTests::aReloadedChunkRejoinsItsNetworkInOnePass);
        TEST_FUNCTIONS.register(
                "onebasicgeneratorrunsthestarterlab",
                () -> PowerFlowGameTests::oneBasicGeneratorRunsTheStarterLab);
        TEST_FUNCTIONS.register(
                "fuelendstopsthelabafterthegeneratorbuffer",
                () -> PowerFlowGameTests::fuelEndStopsTheLabAfterTheGeneratorBuffer);
        TEST_FUNCTIONS.register(
                "achargedmachinestopsfivesecondsafterthenetworklosespower",
                () -> PowerFlowGameTests::aChargedMachineStopsFiveSecondsAfterTheNetworkLosesPower);
        TEST_FUNCTIONS.register(
                "runningmachinesgettheirdrawbeforeanybuffercharges",
                () -> PowerFlowGameTests::runningMachinesGetTheirDrawBeforeAnyBufferCharges);
        TEST_FUNCTIONS.register(
                "leftoverchargesmachinebuffersbeforethegeneratorbuffer",
                () -> PowerFlowGameTests::leftoverChargesMachineBuffersBeforeTheGeneratorBuffer);
        TEST_FUNCTIONS.register(
                "chargingabufferdoesnottripthegenerator",
                () -> PowerFlowGameTests::chargingABufferDoesNotTripTheGenerator);
        TEST_FUNCTIONS.register(
                "aconduitonanypartpowersthemachine",
                () -> PowerFlowGameTests::aConduitOnAnyPartPowersTheMachine);
        TEST_FUNCTIONS.register(
                "ahalfbuiltmachineonalivenetworktakesnoenergy",
                () -> PowerFlowGameTests::aHalfBuiltMachineOnALiveNetworkTakesNoEnergy);
        TEST_FUNCTIONS.register(
                "anidlemachineonalivenetworkshowsthepowereddot",
                () -> PowerFlowGameTests::anIdleMachineOnALiveNetworkShowsThePoweredDot);
        TEST_FUNCTIONS.register(
                "energyisneithermadenorlost", () -> PowerFlowGameTests::energyIsNeitherMadeNorLost);
        TEST_FUNCTIONS.register(
                "anidlenetworkcomputesnosums",
                () -> PowerFlowGameTests::anIdleNetworkComputesNoSums);
        TEST_FUNCTIONS.register(
                "anoffgeneratorstillemptiesitsbufferintothenetwork",
                () -> PowerFlowGameTests::anOffGeneratorStillEmptiesItsBufferIntoTheNetwork);
        TEST_FUNCTIONS.register(
                "ageneratorbesideafencepostpowersit",
                () -> PowerFlowGameTests::aGeneratorBesideAFencePostPowersIt);
        TEST_FUNCTIONS.register(
                "anoldmachinecorethatcomeslaterisfed",
                () -> PowerFlowGameTests::anOldMachineCoreThatComesLaterIsFed);
        TEST_FUNCTIONS.register(
                "arefusedsharestaysinthegenerator",
                () -> PowerFlowGameTests::aRefusedShareStaysInTheGenerator);
        TEST_FUNCTIONS.register(
                "asecondpaddocktripseverygenerator",
                () -> PowerOverloadGameTests::aSecondPaddockTripsEveryGenerator);
        TEST_FUNCTIONS.register(
                "atrippedgeneratorkeepsitsfuel",
                () -> PowerOverloadGameTests::aTrippedGeneratorKeepsItsFuel);
        TEST_FUNCTIONS.register(
                "removingloadstartsthegeneratoragain",
                () -> PowerOverloadGameTests::removingLoadStartsTheGeneratorAgain);
        TEST_FUNCTIONS.register(
                "asecondgeneratorstartsbothagain",
                () -> PowerOverloadGameTests::aSecondGeneratorStartsBothAgain);
        TEST_FUNCTIONS.register(
                "nofuelisnopowernotoverload",
                () -> PowerOverloadGameTests::noFuelIsNoPowerNotOverload);
        TEST_FUNCTIONS.register(
                "overloadtripsoffsharesthesupply",
                () -> PowerOverloadGameTests::overloadTripsOffSharesTheSupply);
        TEST_FUNCTIONS.register(
                "anetworkatitslimitdoesnotflipeverytick",
                () -> PowerOverloadGameTests::aNetworkAtItsLimitDoesNotFlipEveryTick);
        TEST_FUNCTIONS.register(
                "thehoverloadlinefollowsthenetwork",
                () -> GeneratorHoverGameTests::theHoverLoadLineFollowsTheNetwork);
        TEST_FUNCTIONS.register(
                "switchingofftheonlygeneratorisnotanoverload",
                () -> PowerOverloadGameTests::switchingOffTheOnlyGeneratorIsNotAnOverload);
        TEST_FUNCTIONS.register(
                "switchingoffoneoftwogeneratorstripstheother",
                () -> PowerOverloadGameTests::switchingOffOneOfTwoGeneratorsTripsTheOther);
        TEST_FUNCTIONS.register(
                "switchingageneratoronstartsatrippednetworkagain",
                () -> PowerOverloadGameTests::switchingAGeneratorOnStartsATrippedNetworkAgain);
        TEST_FUNCTIONS.register(
                "atripholdsthebufferofanoffgenerator",
                () -> PowerOverloadGameTests::aTripHoldsTheBufferOfAnOffGenerator);
        TEST_FUNCTIONS.register(
                "thehoverstateofanoffgeneratorisoff",
                () -> GeneratorHoverGameTests::theHoverStateOfAnOffGeneratorIsOff);
        TEST_FUNCTIONS.register(
                "thefuellinecountsthelititemandtheslot",
                () -> GeneratorHoverGameTests::theFuelLineCountsTheLitItemAndTheSlot);
        TEST_FUNCTIONS.register(
                "memberskeeptheirpowerstatewhilethegeneratorchunkisunloaded",
                () ->
                        GridMemoryGameTests
                                ::membersKeepTheirPowerStateWhileTheGeneratorChunkIsUnloaded);
        TEST_FUNCTIONS.register(
                "anetworkwithnogeneratorandnoopenendgoesdark",
                () -> GridMemoryGameTests::aNetworkWithNoGeneratorAndNoOpenEndGoesDark);
        TEST_FUNCTIONS.register(
                "aloadedchunkjoinsitsnetworkinonebatch",
                () -> GridMemoryGameTests::aLoadedChunkJoinsItsNetworkInOneBatch);
        TEST_FUNCTIONS.register(
                "anoffgeneratorburnsnothingwhileitschunkisaway",
                () -> GridMemoryGameTests::anOffGeneratorBurnsNothingWhileItsChunkIsAway);
        TEST_FUNCTIONS.register(
                "ageneratorwhosechunkdoesnottickcountsasaway",
                () -> GridMemoryGameTests::aGeneratorWhoseChunkDoesNotTickCountsAsAway);
        TEST_FUNCTIONS.register(
                "aswitchonorarestartburnsnofuelforthetimebefore",
                () -> GridMemoryGameTests::aSwitchOnOrARestartBurnsNoFuelForTheTimeBefore);
        TEST_FUNCTIONS.register(
                "aconsumerontwonetworksstayspoweredwhileeitherispowered",
                () -> GridMemoryGameTests::aConsumerOnTwoNetworksStaysPoweredWhileEitherIsPowered);
        TEST_FUNCTIONS.register(
                "anemptygeneratorthatgetsfuelstartsatrippednetwork",
                () -> PowerOverloadGameTests::anEmptyGeneratorThatGetsFuelStartsATrippedNetwork);
        TEST_FUNCTIONS.register(
                "refuellinganemptytrippedgeneratorstartsthenetworkagain",
                () ->
                        PowerOverloadGameTests
                                ::refuellingAnEmptyTrippedGeneratorStartsTheNetworkAgain);
        TEST_FUNCTIONS.register(
                "takingthefuelofatrippedgeneratorendstheoverload",
                () -> PowerOverloadGameTests::takingTheFuelOfATrippedGeneratorEndsTheOverload);
        TEST_FUNCTIONS.register(
                "thehoverkeychangesonceasecondatmost",
                () -> GeneratorHoverGameTests::theHoverKeyChangesOnceASecondAtMost);
        TEST_FUNCTIONS.register(
                "aconsumerleftonnonetworkgoesunpowered",
                () -> GridMemoryEdgeGameTests::aConsumerLeftOnNoNetworkGoesUnpowered);
        TEST_FUNCTIONS.register(
                "afullpoweredconsumerfromasavedrainsagain",
                () -> GridMemoryEdgeGameTests::aFullPoweredConsumerFromASaveDrainsAgain);
        TEST_FUNCTIONS.register(
                "anetworkwithanawaygeneratordoesnottrip",
                () -> GridMemoryEdgeGameTests::aNetworkWithAnAwayGeneratorDoesNotTrip);
        TEST_FUNCTIONS.register(
                "thegeneratortitleisitsblockname",
                () -> GeneratorScreenGameTests::theGeneratorTitleIsItsBlockName);
        TEST_FUNCTIONS.register(
                "thegeneratormenusyncsburnandenergy",
                () -> GeneratorScreenGameTests::theGeneratorMenuSyncsBurnAndEnergy);
        TEST_FUNCTIONS.register(
                "thescreenbuttonswitchesthegeneratorontheserver",
                () -> GeneratorScreenGameTests::theScreenButtonSwitchesTheGeneratorOnTheServer);
        TEST_FUNCTIONS.register(
                "aconsumeratanunloadedchunkedgekeepsitsflag",
                () -> GridMemoryEdgeGameTests::aConsumerAtAnUnloadedChunkEdgeKeepsItsFlag);
        TEST_FUNCTIONS.register(
                "tabsfollowtheconduitnetwork",
                () -> PowerNetworkTabsGameTests::tabsFollowTheConduitNetwork);
        TEST_FUNCTIONS.register(
                "ageneratoralonelinksthemachinesthattouchit",
                () -> PowerNetworkTabsGameTests::aGeneratorAloneLinksTheMachinesThatTouchIt);
        TEST_FUNCTIONS.register(
                "acutconduitunlinksthemachines",
                () -> PowerNetworkTabsGameTests::aCutConduitUnlinksTheMachines);
        TEST_FUNCTIONS.register(
                "alinkedmachinebeyondeightblocksisoutofreach",
                () -> PowerNetworkTabsGameTests::aLinkedMachineBeyondEightBlocksIsOutOfReach);
        TEST_FUNCTIONS.register(
                "amachineonnonetworkhasnotabs",
                () -> PowerNetworkTabsGameTests::aMachineOnNoNetworkHasNoTabs);
        TEST_FUNCTIONS.register(
                "amachineontwonetworkslinksthemachinesofboth",
                () -> PowerNetworkTabsGameTests::aMachineOnTwoNetworksLinksTheMachinesOfBoth);
        TEST_FUNCTIONS.register(
                "amachinethatjoinsthenetworkshowsatthenextask",
                () -> PowerNetworkTabsGameTests::aMachineThatJoinsTheNetworkShowsAtTheNextAsk);
        TEST_FUNCTIONS.register(
                "alistfoundwhileamachinechunkisawayisnotkept",
                () -> PowerNetworkTabsGameTests::aListFoundWhileAMachineChunkIsAwayIsNotKept);
        TEST_FUNCTIONS.register(
                "anoutsidecablepowersamachine",
                () -> PowerInteropGameTests::anOutsideCablePowersAMachine);
        TEST_FUNCTIONS.register(
                "anoutsidecabletakesthefulloutput",
                () -> PowerInteropGameTests::anOutsideCableTakesTheFullOutput);
        TEST_FUNCTIONS.register(
                "anoutsidecablecannotfillaconduitorapost",
                () -> PowerInteropGameTests::anOutsideCableCannotFillAConduitOrAPost);
        TEST_FUNCTIONS.register(
                "anoutsidecablecannotdrainamachine",
                () -> PowerInteropGameTests::anOutsideCableCannotDrainAMachine);
        TEST_FUNCTIONS.register(
                "atrippedgeneratorgivesnothingtoacable",
                () -> PowerInteropGameTests::aTrippedGeneratorGivesNothingToACable);
        TEST_FUNCTIONS.register(
                "runningmachinesgettheirdrawbeforeanoutsidecable",
                () -> PowerInteropGameTests::runningMachinesGetTheirDrawBeforeAnOutsideCable);
        TEST_FUNCTIONS.register(
                "acreativegeneratornevertrips",
                () -> PowerOverloadGameTests::aCreativeGeneratorNeverTrips);
        TEST_FUNCTIONS.register(
                "azerogeneratorbufferstoresandoffersnothing",
                () -> PowerFlowGameTests::aZeroGeneratorBufferStoresAndOffersNothing);
        TEST_FUNCTIONS.register(
                "agoldconduitjoinsacoppernetwork",
                () -> PowerNetworkGameTests::aGoldConduitJoinsACopperNetwork);
        TEST_FUNCTIONS.register(
                "agoldconduitswapsaplacedcopperoneandgivesitback",
                () -> PowerNetworkGameTests::aGoldConduitSwapsAPlacedCopperOneAndGivesItBack);
        TEST_FUNCTIONS.register(
                "acopperconduitdoesnotswapagoldone",
                () -> PowerNetworkGameTests::aCopperConduitDoesNotSwapAGoldOne);
        TEST_FUNCTIONS.register(
                "aswappedconduitkeepsthenetworkpowered",
                () -> PowerNetworkGameTests::aSwappedConduitKeepsTheNetworkPowered);
        TEST_FUNCTIONS.register(
                "eachendpointhasthelossofitsline",
                () -> PowerNetworkGameTests::eachEndpointHasTheLossOfItsLine);
        TEST_FUNCTIONS.register(
                "aswappedconduitchangesthelossatthenexttick",
                () -> PowerNetworkGameTests::aSwappedConduitChangesTheLossAtTheNextTick);
        TEST_FUNCTIONS.register(
                "anemptygeneratorisnostartandachargedoneis",
                () -> PowerNetworkGameTests::anEmptyGeneratorIsNoStartAndAChargedOneIs);
        TEST_FUNCTIONS.register(
                "twonetworksthatjoinkeeptheirlosses",
                () -> PowerNetworkGameTests::twoNetworksThatJoinKeepTheirLosses);
        TEST_FUNCTIONS.register(
                "acutlinegivesthefarpartitsownloss",
                () -> PowerNetworkGameTests::aCutLineGivesTheFarPartItsOwnLoss);
        TEST_FUNCTIONS.register(
                "anewcellofamachinebesideanearerconduitlowersitsloss",
                () -> PowerNetworkGameTests::aNewCellOfAMachineBesideANearerConduitLowersItsLoss);
        TEST_FUNCTIONS.register(
                "aquietnetworkcomputesnopaths",
                () -> PowerNetworkGameTests::aQuietNetworkComputesNoPaths);
        TEST_FUNCTIONS.register(
                "athousandconduitnetworkcomputesitspathsonce",
                () -> PowerNetworkGameTests::aThousandConduitNetworkComputesItsPathsOnce);
        TEST_FUNCTIONS.register(
                "achangedlosskeycomputesthepathsagain",
                () -> PowerNetworkGameTests::aChangedLossKeyComputesThePathsAgain);
        TEST_FUNCTIONS.register(
                "withtheneargeneratorawaythefargeneratorslinecounts",
                () -> GridMemoryEdgeGameTests::withTheNearGeneratorAwayTheFarGeneratorsLineCounts);
        TEST_FUNCTIONS.register(
                "thefarconsumerspayfortheirlineandthenearonedoesnot",
                () -> PowerFlowGameTests::theFarConsumersPayForTheirLineAndTheNearOneDoesNot);
        TEST_FUNCTIONS.register(
                "abranchdoesnotcostthenearconsumer",
                () -> PowerFlowGameTests::aBranchDoesNotCostTheNearConsumer);
        TEST_FUNCTIONS.register(
                "aswitchedoffneargeneratorwithanemptybuffergivesnofreeline",
                () ->
                        PowerFlowGameTests
                                ::aSwitchedOffNearGeneratorWithAnEmptyBufferGivesNoFreeLine);
        TEST_FUNCTIONS.register(
                "aneargeneratorthatrunsouthandsthelinetothefarone",
                () -> PowerFlowGameTests::aNearGeneratorThatRunsOutHandsTheLineToTheFarOne);
        TEST_FUNCTIONS.register(
                "areceiverthattakeslesscostsless",
                () -> PowerFlowGameTests::aReceiverThatTakesLessCostsLess);
        TEST_FUNCTIONS.register(
                "alongcopperlinetripsageneratorthatashortonedoesnot",
                () -> PowerOverloadGameTests::aLongCopperLineTripsAGeneratorThatAShortOneDoesNot);
        TEST_FUNCTIONS.register(
                "agoldlineofthesamelengthdoesnottrip",
                () -> PowerOverloadGameTests::aGoldLineOfTheSameLengthDoesNotTrip);
        TEST_FUNCTIONS.register(
                "arestthatnoreceivercanbepaidfromislostinthattick",
                () -> PowerOverloadGameTests::aRestThatNoReceiverCanBePaidFromIsLostInThatTick);
        TEST_FUNCTIONS.register(
                "alastfeisdeliveredwhileareceivercanbepaid",
                () -> PowerOverloadGameTests::aLastFeIsDeliveredWhileAReceiverCanBePaid);
        TEST_FUNCTIONS.register(
                "aloweredlossstartsatrippednetworkagain",
                () -> PowerOverloadGameTests::aLoweredLossStartsATrippedNetworkAgain);
        TEST_FUNCTIONS.register(
                "afargeneratorrestartsatrippedline",
                () -> PowerOverloadGameTests::aFarGeneratorRestartsATrippedLine);
        TEST_FUNCTIONS.register(
                "replacingaconduitkeepsanoverloadedlinetripped",
                () -> PowerOverloadGameTests::replacingAConduitKeepsAnOverloadedLineTripped);
        TEST_FUNCTIONS.register(
                "anoldconduitblockidgivesthecable",
                () -> IdAliasGameTests::anOldConduitBlockIdGivesTheCable);
        TEST_FUNCTIONS.register(
                "anoldconduititemstackloadsasthecable",
                () -> IdAliasGameTests::anOldConduitItemStackLoadsAsTheCable);
        TEST_FUNCTIONS.register(
                "anoldconduitblockstateloadswithitsarms",
                () -> IdAliasGameTests::anOldConduitBlockStateLoadsWithItsArms);
        TEST_FUNCTIONS.register(
                "anoldconduitblockentityloadsonthecable",
                () -> IdAliasGameTests::anOldConduitBlockEntityLoadsOnTheCable);
        TEST_FUNCTIONS.register(
                "advancedgeneratorbaseshiftclickstopsafteronemove",
                () -> GeneratorScreenGameTests::advancedGeneratorBaseShiftClickStopsAfterOneMove);
        TEST_FUNCTIONS.register(
                "advancedgeneratorbaseshiftclickfillsseveralfuelslots",
                () ->
                        GeneratorScreenGameTests
                                ::advancedGeneratorBaseShiftClickFillsSeveralFuelSlots);
        TEST_FUNCTIONS.register(
                "advancedgeneratorbasepushestoanewcableonthenexttick",
                () -> PowerInteropGameTests::advancedGeneratorBasePushesToANewCableOnTheNextTick);
        TEST_FUNCTIONS.register(
                "advancedgeneratoritemplacessixteencellsineachfacing",
                () ->
                        AdvancedGeneratorBlockGameTests
                                ::advancedGeneratorItemPlacesSixteenCellsInEachFacing);
        TEST_FUNCTIONS.register(
                "advancedgeneratorneedsallsixteencellsfree",
                () -> AdvancedGeneratorBlockGameTests::advancedGeneratorNeedsAllSixteenCellsFree);
        TEST_FUNCTIONS.register(
                "advancedgeneratorisrefusedbyanentityinanycell",
                () ->
                        AdvancedGeneratorBlockGameTests
                                ::advancedGeneratorIsRefusedByAnEntityInAnyCell);
        TEST_FUNCTIONS.register(
                "advancedgeneratorisrefusedaroundtheplayer",
                () -> AdvancedGeneratorBlockGameTests::advancedGeneratorIsRefusedAroundThePlayer);
        TEST_FUNCTIONS.register(
                "advancedgeneratorisrefusedatthebuildheightandtheworldborder",
                () ->
                        AdvancedGeneratorBlockGameTests
                                ::advancedGeneratorIsRefusedAtTheBuildHeightAndTheWorldBorder);
        TEST_FUNCTIONS.register(
                "advancedgeneratorleavesthegeneratorbesideitwhole",
                () ->
                        AdvancedGeneratorBlockGameTests
                                ::advancedGeneratorLeavesTheGeneratorBesideItWhole);
        TEST_FUNCTIONS.register(
                "advancedgeneratorcorefindsagapafteraloadandbreaksonce",
                () ->
                        AdvancedGeneratorBlockGameTests
                                ::advancedGeneratorCoreFindsAGapAfterALoadAndBreaksOnce);
        TEST_FUNCTIONS.register(
                "advancedgeneratororphancellgoesatitsnextuse",
                () -> AdvancedGeneratorBlockGameTests::advancedGeneratorOrphanCellGoesAtItsNextUse);
        TEST_FUNCTIONS.register(
                "advancedgeneratorpartgivesnoslotwithoutaloadedcore",
                () ->
                        AdvancedGeneratorBlockGameTests
                                ::advancedGeneratorPartGivesNoSlotWithoutALoadedCore);
        TEST_FUNCTIONS.register(
                "advancedgeneratorgivesenergythroughapartcell",
                () ->
                        AdvancedGeneratorBlockGameTests
                                ::advancedGeneratorGivesEnergyThroughAPartCell);
        TEST_FUNCTIONS.register(
                "advancedgeneratorjoinsonenetworkwithonesourcefromanycell",
                () ->
                        AdvancedGeneratorBlockGameTests
                                ::advancedGeneratorJoinsOneNetworkWithOneSourceFromAnyCell);
        TEST_FUNCTIONS.register(
                "advancedgeneratorgetsplainconduitarmsonlyatitssockets",
                () ->
                        AdvancedGeneratorBlockGameTests
                                ::advancedGeneratorGetsPlainConduitArmsOnlyAtItsSockets);
        TEST_FUNCTIONS.register(
                "advancedgeneratorgivesnocomparatorsignal",
                () -> AdvancedGeneratorBlockGameTests::advancedGeneratorGivesNoComparatorSignal);
        TEST_FUNCTIONS.register(
                "mirroredwatertankswaitforhandover",
                () -> TurnedLabGameTests::mirroredWaterTanksWaitForHandover);
        TEST_FUNCTIONS.register(
                "anoutsidecablewakesamachineaboveitscapacity",
                () -> PowerInteropGameTests::anOutsideCableWakesAMachineAboveItsCapacity);
        TEST_FUNCTIONS.register(
                "offhandpartfitsanunfinishedgenerator",
                () -> AdvancedGeneratorBlockGameTests::offHandPartFitsAnUnfinishedGenerator);
        TEST_FUNCTIONS.register(
                "anunfinishedgeneratornamesitsnextpartateverycell",
                () ->
                        AdvancedGeneratorBlockGameTests
                                ::anUnfinishedGeneratorNamesItsNextPartAtEveryCell);
        TEST_FUNCTIONS.register(
                "advancedgeneratorpartshowsthecoreshoverlines",
                () ->
                        AdvancedGeneratorBlockGameTests
                                ::advancedGeneratorPartShowsTheCoresHoverLines);
        TEST_FUNCTIONS.register(
                "advancedgeneratorstartsoff",
                () -> AdvancedGeneratorBreakerGameTests::advancedGeneratorStartsOff);
        TEST_FUNCTIONS.register(
                "advancedgeneratorpumpclickstartsitattick63",
                () ->
                        AdvancedGeneratorBreakerGameTests
                                ::advancedGeneratorPumpClickStartsItAtTick63);
        TEST_FUNCTIONS.register(
                "advancedgeneratorignoresaclickwhilestarting",
                () ->
                        AdvancedGeneratorBreakerGameTests
                                ::advancedGeneratorIgnoresAClickWhileStarting);
        TEST_FUNCTIONS.register(
                "advancedgeneratorsecondclickswitchesitoff",
                () -> AdvancedGeneratorBreakerGameTests::advancedGeneratorSecondClickSwitchesItOff);
        TEST_FUNCTIONS.register(
                "advancedgeneratorignoresaclickintheoffstroke",
                () ->
                        AdvancedGeneratorBreakerGameTests
                                ::advancedGeneratorIgnoresAClickInTheOffStroke);
        TEST_FUNCTIONS.register(
                "advancedgeneratorsneakclickpumps",
                () -> AdvancedGeneratorBreakerGameTests::advancedGeneratorSneakClickPumps);
        TEST_FUNCTIONS.register(
                "advancedgeneratorkeepseachstateacrossareload",
                () ->
                        AdvancedGeneratorBreakerGameTests
                                ::advancedGeneratorKeepsEachStateAcrossAReload);
        TEST_FUNCTIONS.register(
                "advancedgeneratorendsasavedstartatitsowntick",
                () ->
                        AdvancedGeneratorBreakerGameTests
                                ::advancedGeneratorEndsASavedStartAtItsOwnTick);
        TEST_FUNCTIONS.register(
                "advancedgeneratorupdatetagservesafreshclient",
                () ->
                        AdvancedGeneratorBreakerGameTests
                                ::advancedGeneratorUpdateTagServesAFreshClient);
        TEST_FUNCTIONS.register(
                "advancedgeneratorsyncsastateedgeonceatthenexttick",
                () ->
                        AdvancedGeneratorBreakerGameTests
                                ::advancedGeneratorSyncsAStateEdgeOnceAtTheNextTick);
        TEST_FUNCTIONS.register(
                "advancedgeneratormakes800fepertick",
                () -> AdvancedGeneratorBreakerGameTests::advancedGeneratorMakes800FePerTick);
        TEST_FUNCTIONS.register(
                "advancedgeneratorburnsonecoalfor3200ticks",
                () -> AdvancedGeneratorBreakerGameTests::advancedGeneratorBurnsOneCoalFor3200Ticks);
        TEST_FUNCTIONS.register(
                "advancedgeneratorbufferstopsat80000",
                () -> AdvancedGeneratorBreakerGameTests::advancedGeneratorBufferStopsAt80000);
        TEST_FUNCTIONS.register(
                "advancedgeneratorburnsitsslotsinreadingorder",
                () ->
                        AdvancedGeneratorBreakerGameTests
                                ::advancedGeneratorBurnsItsSlotsInReadingOrder);
        TEST_FUNCTIONS.register(
                "advancedgeneratortimeawayburnsfuelandmakesenergy",
                () ->
                        AdvancedGeneratorBreakerGameTests
                                ::advancedGeneratorTimeAwayBurnsFuelAndMakesEnergy);
        TEST_FUNCTIONS.register(
                "advancedgeneratoremptyslotleavesnofuelkey",
                () -> AdvancedGeneratorBreakerGameTests::advancedGeneratorEmptySlotLeavesNoFuelKey);
        TEST_FUNCTIONS.register(
                "advancedgeneratorruns80postsandridesat81",
                () -> AdvancedGeneratorOverloadGameTests::advancedGeneratorRuns80PostsAndRidesAt81);
        TEST_FUNCTIONS.register(
                "advancedgeneratorpays396feedsthentrips",
                () -> AdvancedGeneratorOverloadGameTests::advancedGeneratorPays396FeedsThenTrips);
        TEST_FUNCTIONS.register(
                "advancedgeneratorstaystrippeduntiltwopumpclicks",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorStaysTrippedUntilTwoPumpClicks);
        TEST_FUNCTIONS.register(
                "advancedgeneratordoesnottripwhentheloadfallsintime",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorDoesNotTripWhenTheLoadFallsInTime);
        TEST_FUNCTIONS.register(
                "advancedgeneratordropsitsrideflagwhenthenetworkisbuiltagain",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorDropsItsRideFlagWhenTheNetworkIsBuiltAgain);
        TEST_FUNCTIONS.register(
                "advancedgeneratorridefollowsarisingload",
                () -> AdvancedGeneratorOverloadGameTests::advancedGeneratorRideFollowsARisingLoad);
        TEST_FUNCTIONS.register(
                "advancedgeneratorridelastswhiletheconsumerstakelittle",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorRideLastsWhileTheConsumersTakeLittle);
        TEST_FUNCTIONS.register(
                "advancedgeneratorsyncsitsenergyevery4ticksonaride",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorSyncsItsEnergyEvery4TicksOnARide);
        TEST_FUNCTIONS.register(
                "advancedgeneratordoorandmenuagreeonthestoredenergy",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorDoorAndMenuAgreeOnTheStoredEnergy);
        TEST_FUNCTIONS.register(
                "advancedgeneratorextrasequaltheneedwithtworiders",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorExtrasEqualTheNeedWithTwoRiders);
        TEST_FUNCTIONS.register(
                "advancedgeneratorridegivesnoextratoanoutsidecable",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorRideGivesNoExtraToAnOutsideCable);
        TEST_FUNCTIONS.register(
                "advancedgeneratorandbasicpay1000and200andtriptogether",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorAndBasicPay1000And200AndTripTogether);
        TEST_FUNCTIONS.register(
                "advancedgeneratorriderwithoutfuelgivesnoreserveandshowsnofuel",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorRiderWithoutFuelGivesNoReserveAndShowsNoFuel);
        TEST_FUNCTIONS.register(
                "advancedgeneratordoesnottripattheendofitsfuel",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorDoesNotTripAtTheEndOfItsFuel);
        TEST_FUNCTIONS.register(
                "advancedgeneratorthatisoffisnottrippedanditsbufferisheld",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorThatIsOffIsNotTrippedAndItsBufferIsHeld);
        TEST_FUNCTIONS.register(
                "advancedgeneratorthatstartsjoinsatrippednetwork",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorThatStartsJoinsATrippedNetwork);
        TEST_FUNCTIONS.register(
                "advancedgeneratorridesanoverloadinitspoweronshow",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorRidesAnOverloadInItsPowerOnShow);
        TEST_FUNCTIONS.register(
                "advancedgeneratorreloadinaridedecidesagain",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorReloadInARideDecidesAgain);
        TEST_FUNCTIONS.register(
                "advancedgeneratorcreativekeepsthenetworkpowered",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorCreativeKeepsTheNetworkPowered);
        TEST_FUNCTIONS.register(
                "advancedgeneratortripsdisabledduringridesharessupply",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorTripsDisabledDuringRideSharesSupply);
        TEST_FUNCTIONS.register(
                "advancedgeneratorridepaysforcopperandgold",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorRidePaysForCopperAndGold);
        TEST_FUNCTIONS.register(
                "advancedgeneratortripkeepsitslinepriceuntilanothersourcejoins",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorTripKeepsItsLinePriceUntilAnotherSourceJoins);
        TEST_FUNCTIONS.register(
                "advancedgeneratorsmallreservetripswithoutpaying",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorSmallReserveTripsWithoutPaying);
        TEST_FUNCTIONS.register(
                "advancedgeneratorkepttripletsanotherride",
                () -> AdvancedGeneratorOverloadGameTests::advancedGeneratorKeptTripLetsAnotherRide);
        TEST_FUNCTIONS.register(
                "advancedgeneratorkepttripholdsanoffneighbour",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorKeptTripHoldsAnOffNeighbour);
        TEST_FUNCTIONS.register(
                "advancedgeneratorjoinsatrippedbasicandtripsatonce",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorJoinsATrippedBasicAndTripsAtOnce);
        TEST_FUNCTIONS.register(
                "advancedgeneratoroffbufferdelaysreserveuse",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorOffBufferDelaysReserveUse);
        TEST_FUNCTIONS.register(
                "advancedgeneratorstoppedriderdrainsalone",
                () -> AdvancedGeneratorOverloadGameTests::advancedGeneratorStoppedRiderDrainsAlone);
        TEST_FUNCTIONS.register(
                "advancedgeneratorstoppedriderisheldbythebasic",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorStoppedRiderIsHeldByTheBasic);
        TEST_FUNCTIONS.register(
                "advancedgeneratorsecondstartendstheride",
                () -> AdvancedGeneratorOverloadGameTests::advancedGeneratorSecondStartEndsTheRide);
        TEST_FUNCTIONS.register(
                "advancedgeneratorsharedconsumerstayspowered",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorSharedConsumerStaysPowered);
        TEST_FUNCTIONS.register(
                "advancedgeneratorrideendswithnotriponanopennetwork",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorRideEndsWithNoTripOnAnOpenNetwork);
        TEST_FUNCTIONS.register(
                "advancedgeneratorridewaitsingridmemory",
                () -> AdvancedGeneratorOverloadGameTests::advancedGeneratorRideWaitsInGridMemory);
        TEST_FUNCTIONS.register(
                "advancedgeneratorquietmixedgridkeepsitspathsandsums",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::advancedGeneratorQuietMixedGridKeepsItsPathsAndSums);
        TEST_FUNCTIONS.register(
                "advancedgeneratorrepairsfutureoffclocks",
                () -> AdvancedGeneratorBreakerGameTests::advancedGeneratorRepairsFutureOffClocks);
        TEST_FUNCTIONS.register(
                "advancedgeneratorrepairsfuturestartingclocks",
                () ->
                        AdvancedGeneratorBreakerGameTests
                                ::advancedGeneratorRepairsFutureStartingClocks);
        TEST_FUNCTIONS.register(
                "advancedgeneratoropensitsownmenubesidethepump",
                () ->
                        AdvancedGeneratorMenuGameTests
                                ::advancedGeneratorOpensItsOwnMenuBesideThePump);
        TEST_FUNCTIONS.register(
                "advancedgeneratormenuhas26dataslotsonbothsides",
                () ->
                        AdvancedGeneratorMenuGameTests
                                ::advancedGeneratorMenuHas26DataSlotsOnBothSides);
        TEST_FUNCTIONS.register(
                "advancedgeneratormenubuttonpumps",
                () -> AdvancedGeneratorMenuGameTests::advancedGeneratorMenuButtonPumps);
        TEST_FUNCTIONS.register(
                "advancedgeneratormenumovesfuelwithshiftclickandrefusesstone",
                () ->
                        AdvancedGeneratorMenuGameTests
                                ::advancedGeneratorMenuMovesFuelWithShiftClickAndRefusesStone);
        TEST_FUNCTIONS.register(
                "advancedgeneratormenushowsvaluesabove65535",
                () -> AdvancedGeneratorMenuGameTests::advancedGeneratorMenuShowsValuesAbove65535);
        TEST_FUNCTIONS.register(
                "advancedgeneratormenushowsthehold",
                () -> AdvancedGeneratorMenuGameTests::advancedGeneratorMenuShowsTheHold);
        TEST_FUNCTIONS.register(
                "advancedgeneratormenufueltimeusestheserversfactor",
                () ->
                        AdvancedGeneratorMenuGameTests
                                ::advancedGeneratorMenuFuelTimeUsesTheServersFactor);
        TEST_FUNCTIONS.register(
                "advancedgeneratorplaysitsownsoundeventsatitscentre",
                () ->
                        AdvancedGeneratorMenuGameTests
                                ::advancedGeneratorPlaysItsOwnSoundEventsAtItsCentre);
        TEST_FUNCTIONS.register(
                "advancedgeneratorcraftsinagrid",
                () -> AdvancedGeneratorRecipeGameTests::advancedGeneratorCraftsInAGrid);
        TEST_FUNCTIONS.register(
                "advancedgeneratortakesadyeandusesone",
                () -> AdvancedGeneratorDyeGameTests::advancedGeneratorTakesADyeAndUsesOne);
        TEST_FUNCTIONS.register(
                "advancedgeneratorsamecolourusesnodye",
                () -> AdvancedGeneratorDyeGameTests::advancedGeneratorSameColourUsesNoDye);
        TEST_FUNCTIONS.register(
                "advancedgeneratorcreativeplayerkeepsthedye",
                () -> AdvancedGeneratorDyeGameTests::advancedGeneratorCreativePlayerKeepsTheDye);
        TEST_FUNCTIONS.register(
                "advancedgeneratoradventureplayerchangesnothing",
                () ->
                        AdvancedGeneratorDyeGameTests
                                ::advancedGeneratorAdventurePlayerChangesNothing);
        TEST_FUNCTIONS.register(
                "advancedgeneratorlockrefusesthedye",
                () -> AdvancedGeneratorDyeGameTests::advancedGeneratorLockRefusesTheDye);
        TEST_FUNCTIONS.register(
                "advancedgeneratordyeonthepumpdoesnotswitchit",
                () -> AdvancedGeneratorDyeGameTests::advancedGeneratorDyeOnThePumpDoesNotSwitchIt);
        TEST_FUNCTIONS.register(
                "advancedgeneratordyeonanycellcoloursthecore",
                () -> AdvancedGeneratorDyeGameTests::advancedGeneratorDyeOnAnyCellColoursTheCore);
        TEST_FUNCTIONS.register(
                "advancedgeneratordyeopensnomenu",
                () -> AdvancedGeneratorDyeGameTests::advancedGeneratorDyeOpensNoMenu);
        TEST_FUNCTIONS.register(
                "advancedgeneratorwetspongeclearsthecolourandstayswet",
                () ->
                        AdvancedGeneratorDyeGameTests
                                ::advancedGeneratorWetSpongeClearsTheColourAndStaysWet);
        TEST_FUNCTIONS.register(
                "advancedgeneratorkeepsitscolouracrossareload",
                () -> AdvancedGeneratorDyeGameTests::advancedGeneratorKeepsItsColourAcrossAReload);
        TEST_FUNCTIONS.register(
                "advancedgeneratorcolourisintheupdatetagandclearsthere",
                () ->
                        AdvancedGeneratorDyeGameTests
                                ::advancedGeneratorColourIsInTheUpdateTagAndClearsThere);
        TEST_FUNCTIONS.register(
                "advancedgeneratordyeleavesthecreativegeneratoralone",
                () ->
                        AdvancedGeneratorDyeGameTests
                                ::advancedGeneratorDyeLeavesTheCreativeGeneratorAlone);
        TEST_FUNCTIONS.register(
                "advancedgeneratorstartsonthedirectline",
                () -> AdvancedGeneratorOverloadGameTests::advancedGeneratorStartsOnTheDirectLine);
        TEST_FUNCTIONS.register(
                "advancedgeneratortripsonstartabove800",
                () -> AdvancedGeneratorOverloadGameTests::advancedGeneratorTripsOnStartAbove800);
        TEST_FUNCTIONS.register(
                "advancedgeneratorshowschargebeforefirsttick",
                () ->
                        AdvancedGeneratorBreakerGameTests
                                ::advancedGeneratorShowsChargeBeforeFirstTick);
        TEST_FUNCTIONS.register(
                "advancedgeneratorhoveruseshours",
                () -> AdvancedGeneratorBreakerGameTests::advancedGeneratorHoverUsesHours);
        TEST_FUNCTIONS.register(
                "waterandlavaleaveeverylabblockstanding",
                () -> SolidBlockReloadGameTests::waterAndLavaLeaveEveryLabBlockStanding);
        TEST_FUNCTIONS.register(
                "advancedgeneratordropqueryalonechangesnothing",
                () -> AdvancedGeneratorBlockGameTests::aQuestionForTheDropsAloneChangesNothing);
        TEST_FUNCTIONS.register(
                "adyedadvancedgeneratorinanexplosionstilldropsexactlyoneitemwithitsdye",
                () ->
                        AdvancedGeneratorDyeGameTests
                                ::aDyedAdvancedGeneratorInAnExplosionStillDropsExactlyOneItemWithItsDye);
        TEST_FUNCTIONS.register(
                "anidlesequencerwithafullbufferonatrippedlineislitfor100ticksandthendark",
                () ->
                        BlackoutGameTests
                                ::anIdleSequencerWithAFullBufferOnATrippedLineIsLitFor100TicksAndThenDark);
        TEST_FUNCTIONS.register(
                "itislitinthetickafterthelineisback",
                () -> BlackoutGameTests::itIsLitInTheTickAfterTheLineIsBack);
        TEST_FUNCTIONS.register(
                "anidlesequencerwithafullbufferandnolinestayslit",
                () -> BlackoutGameTests::anIdleSequencerWithAFullBufferAndNoLineStaysLit);
        TEST_FUNCTIONS.register(
                "acablewithnogeneratorisadarkline",
                () -> BlackoutGameTests::aCableWithNoGeneratorIsADarkLine);
        TEST_FUNCTIONS.register(
                "anewmachinebesideadeadcabledoesnotlightfor5seconds",
                () -> BlackoutGameTests::aNewMachineBesideADeadCableDoesNotLightFor5Seconds);
        TEST_FUNCTIONS.register(
                "aprocessorwithawaitingjobdoesnoworkstepinthedark",
                () -> BlackoutGameTests::aProcessorWithAWaitingJobDoesNoWorkStepInTheDark);
        TEST_FUNCTIONS.register(
                "itstartsagainonpower", () -> BlackoutGameTests::itStartsAgainOnPower);
        TEST_FUNCTIONS.register(
                "aninputandachangedsettingeachcostonerulescheckinthedark",
                () -> BlackoutGameTests::anInputAndAChangedSettingEachCostOneRulesCheckInTheDark);
        TEST_FUNCTIONS.register(
                "awaitingsequencershowsitsstillmodel60ticksafteritwentdark",
                () -> BlackoutGameTests::aWaitingSequencerShowsItsStillModel60TicksAfterItWentDark);
        TEST_FUNCTIONS.register(
                "awaitingsequencerthatneverhadpoweralsokeepsitslookfor60ticks",
                () ->
                        BlackoutGameTests
                                ::aWaitingSequencerThatNeverHadPowerAlsoKeepsItsLookFor60Ticks);
        TEST_FUNCTIONS.register(
                "afteraloadinthedarkthestillmodelshowsatonceandnoturnoffplays",
                () ->
                        BlackoutGameTests
                                ::afterALoadInTheDarkTheStillModelShowsAtOnceAndNoTurnOffPlays);
        TEST_FUNCTIONS.register(
                "aprinterwhosejobwaitswithnoprogressisanimatedattick59andstillattick60",
                () ->
                        BlackoutGameTests
                                ::aPrinterWhoseJobWaitsWithNoProgressIsAnimatedAtTick59AndStillAtTick60);
        TEST_FUNCTIONS.register(
                "aprinterwithahalfmadeeggkeepsitsrendererattick59andattick60",
                () ->
                        BlackoutGameTests
                                ::aPrinterWithAHalfMadeEggKeepsItsRendererAtTick59AndAtTick60);
        TEST_FUNCTIONS.register(
                "aprinterwithanegginitsoutputkeepsitsrendererinthedark",
                () -> BlackoutGameTests::aPrinterWithAnEggInItsOutputKeepsItsRendererInTheDark);
        TEST_FUNCTIONS.register(
                "anincubatorinthedarkstillcountsitsstalledegg",
                () -> BlackoutGameTests::anIncubatorInTheDarkStillCountsItsStalledEgg);
        TEST_FUNCTIONS.register(
                "amachinefedbyanoutsidecablebesideadeadnublarcablestayslit",
                () -> BlackoutGameTests::aMachineFedByAnOutsideCableBesideADeadNublarCableStaysLit);
        TEST_FUNCTIONS.register(
                "adarkidlemachinebesideadeadnublarcablelightswhenoutsidepowercomeswithnootherchange",
                () ->
                        BlackoutGameTests
                                ::aDarkIdleMachineBesideADeadNublarCableLightsWhenOutsidePowerComesWithNoOtherChange);
        TEST_FUNCTIONS.register(
                "arecoverywithafullbufferissaved",
                () -> BlackoutGameTests::aRecoveryWithAFullBufferIsSaved);
        TEST_FUNCTIONS.register(
                "whentheoutsidecablegoesarunstartsandstopsafterthegraceandthemachineisdark",
                () ->
                        BlackoutGameTests
                                ::whenTheOutsideCableGoesARunStartsAndStopsAfterTheGraceAndTheMachineIsDark);
        TEST_FUNCTIONS.register(
                "thesamewithasaveandaloadinbetween",
                () -> BlackoutGameTests::theSameWithASaveAndALoadInBetween);
        TEST_FUNCTIONS.register(
                "afullmachinethatdrawsnothingstayslitaftertheoutsidecablegoes",
                () ->
                        BlackoutGameTests
                                ::aFullMachineThatDrawsNothingStaysLitAfterTheOutsideCableGoes);
        TEST_FUNCTIONS.register(
                "asaveandloadinthedarkwiththegeneratorawaystaysdark",
                () -> BlackoutGameTests::aSaveAndLoadInTheDarkWithTheGeneratorAwayStaysDark);
        TEST_FUNCTIONS.register(
                "acableremovedwhilethemachinewasunloadedleavesthemachineonnoline",
                () ->
                        BlackoutGameTests
                                ::aCableRemovedWhileTheMachineWasUnloadedLeavesTheMachineOnNoLine);
        TEST_FUNCTIONS.register(
                "beginonadarksequencersaysnopower",
                () -> BlackoutGameTests::beginOnADarkSequencerSaysNoPower);
        TEST_FUNCTIONS.register(
                "aworkingmachineonatrippedlinestopsafter5secondsasbefore",
                () -> BlackoutGameTests::aWorkingMachineOnATrippedLineStopsAfter5SecondsAsBefore);
        TEST_FUNCTIONS.register(
                "onefulladvancedgeneratorat1000feshows20secondsatthestart10after200ticksandtripsafter396",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::oneFullAdvancedGeneratorAt1000FeShows20SecondsAtTheStart10After200TicksAndTripsAfter396);
        TEST_FUNCTIONS.register(
                "twogeneratorsshowtheircommontime",
                () -> AdvancedGeneratorOverloadGameTests::twoGeneratorsShowTheirCommonTime);
        TEST_FUNCTIONS.register(
                "whentheloadfallsbelowthesupplythetextgoes",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::whenTheLoadFallsBelowTheSupplyTheTextGoes);
        TEST_FUNCTIONS.register(
                "asteadyloadsyncsthetriptimeonce",
                () -> AdvancedGeneratorOverloadGameTests::aSteadyLoadSyncsTheTripTimeOnce);
        TEST_FUNCTIONS.register(
                "adeficitof1feshowsmorethan32767secondsonthescreenandinthehoverbox",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::aDeficitOf1FeShowsMoreThan32767SecondsOnTheScreenAndInTheHoverBox);
        TEST_FUNCTIONS.register(
                "thehoverlineskeychangeswitheachshownsecond",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::theHoverLinesKeyChangesWithEachShownSecond);
        TEST_FUNCTIONS.register(
                "achangedloadmovesthetriptimeonboththescreenandthehoverbox",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::aChangedLoadMovesTheTripTimeOnBothTheScreenAndTheHoverBox);
        TEST_FUNCTIONS.register(
                "thewarningplayswithinonetickandthenevery50ticks",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::theWarningPlaysWithinOneTickAndThenEvery50Ticks);
        TEST_FUNCTIONS.register(
                "thebreakerplaysonceatthetrip",
                () -> AdvancedGeneratorOverloadGameTests::theBreakerPlaysOnceAtTheTrip);
        TEST_FUNCTIONS.register(
                "aloadthatdropsearlygivesnobreaker",
                () -> AdvancedGeneratorOverloadGameTests::aLoadThatDropsEarlyGivesNoBreaker);
        TEST_FUNCTIONS.register(
                "analmostemptyreservegivesthebreakerwithnowarningfirst",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::anAlmostEmptyReserveGivesTheBreakerWithNoWarningFirst);
        TEST_FUNCTIONS.register(
                "theendofthefuelgivesneither",
                () -> AdvancedGeneratorOverloadGameTests::theEndOfTheFuelGivesNeither);
        TEST_FUNCTIONS.register(
                "aswitchedoffgeneratorofaridinglinegivesnowarning",
                () ->
                        AdvancedGeneratorOverloadGameTests
                                ::aSwitchedOffGeneratorOfARidingLineGivesNoWarning);
        TEST_FUNCTIONS.register(
                "withtimefrozenthepowertickmovesnoenergy",
                () -> PowerNetworkGameTests::withTimeFrozenThePowerTickMovesNoEnergy);
        TEST_FUNCTIONS.register(
                "onestepmovesonetickofpower",
                () -> PowerNetworkGameTests::oneStepMovesOneTickOfPower);
        TEST_FUNCTIONS.register(
                "afullidlemachineinthedarklightswhenanoutsidecablefeedsit",
                () -> BlackoutGameTests::aFullIdleMachineInTheDarkLightsWhenAnOutsideCableFeedsIt);
        TEST_FUNCTIONS.register(
                "ajobputintoafulldarkmachinerunsonanoutsidecable",
                () -> BlackoutGameTests::aJobPutIntoAFullDarkMachineRunsOnAnOutsideCable);
        TEST_FUNCTIONS.register(
                "amachinebuiltfromitspartsbesideadeadcableisdarkatonce",
                () -> BlackoutGameTests::aMachineBuiltFromItsPartsBesideADeadCableIsDarkAtOnce);
        TEST_FUNCTIONS.register(
                "turnedlabplainnorotation", () -> TurnedLabGameTests::turnedLabPlainNoRotation);
        TEST_FUNCTIONS.register(
                "turnedlabplainclockwise90", () -> TurnedLabGameTests::turnedLabPlainClockwise90);
        TEST_FUNCTIONS.register(
                "turnedlabplainhalfturn", () -> TurnedLabGameTests::turnedLabPlainHalfTurn);
        TEST_FUNCTIONS.register(
                "turnedlabplaincounterclockwise90",
                () -> TurnedLabGameTests::turnedLabPlainCounterclockwise90);
        TEST_FUNCTIONS.register(
                "turnedlableftrightnorotation",
                () -> TurnedLabGameTests::turnedLabLeftRightNoRotation);
        TEST_FUNCTIONS.register(
                "turnedlableftrightclockwise90",
                () -> TurnedLabGameTests::turnedLabLeftRightClockwise90);
        TEST_FUNCTIONS.register(
                "turnedlableftrighthalfturn", () -> TurnedLabGameTests::turnedLabLeftRightHalfTurn);
        TEST_FUNCTIONS.register(
                "turnedlableftrightcounterclockwise90",
                () -> TurnedLabGameTests::turnedLabLeftRightCounterclockwise90);
        TEST_FUNCTIONS.register(
                "turnedlabfrontbacknorotation",
                () -> TurnedLabGameTests::turnedLabFrontBackNoRotation);
        TEST_FUNCTIONS.register(
                "turnedlabfrontbackclockwise90",
                () -> TurnedLabGameTests::turnedLabFrontBackClockwise90);
        TEST_FUNCTIONS.register(
                "turnedlabfrontbackhalfturn", () -> TurnedLabGameTests::turnedLabFrontBackHalfTurn);
        TEST_FUNCTIONS.register(
                "turnedlabfrontbackcounterclockwise90",
                () -> TurnedLabGameTests::turnedLabFrontBackCounterclockwise90);
        TEST_FUNCTIONS.register(
                "atemplatewithnoturnkeepseverypartcell",
                () -> TurnedLabGameTests::aTemplateWithNoTurnKeepsEveryPartCell);
        TEST_FUNCTIONS.register(
                "amirroredmachinesavedbeforeitsfirsttickkeepsitscontents",
                () -> TurnedLabGameTests::aMirroredMachineSavedBeforeItsFirstTickKeepsItsContents);
        TEST_FUNCTIONS.register(
                "amirroredmachinewhosesourcecellloadslaterwaitsandthentakesitscontents",
                () ->
                        TurnedLabGameTests
                                ::aMirroredMachineWhoseSourceCellLoadsLaterWaitsAndThenTakesItsContents);
        TEST_FUNCTIONS.register(
                "preparereplaytakesahandoverandgivesupthetime",
                () -> TurnedLabGameTests::prepareReplayTakesAHandoverAndGivesUpTheTime);
        TEST_FUNCTIONS.register(
                "preparereplaywaitsforahandoversource",
                () -> TurnedLabGameTests::prepareReplayWaitsForAHandoverSource);
        TEST_FUNCTIONS.register(
                "amirroredmachinewhosemasterisbrokenbeforeitsfirsttickdropsitscontentsonce",
                () ->
                        TurnedLabGameTests
                                ::aMirroredMachineWhoseMasterIsBrokenBeforeItsFirstTickDropsItsContentsOnce);
        TEST_FUNCTIONS.register(
                "amirroredmachinewhosesourcecellisbrokenbeforeitsfirsttickdropsitscontentsonce",
                () ->
                        TurnedLabGameTests
                                ::aMirroredMachineWhoseSourceCellIsBrokenBeforeItsFirstTickDropsItsContentsOnce);
        TEST_FUNCTIONS.register(
                "amirroredadvancedgeneratorwhosecoreisbrokenbeforeitsfirsttickdropsitscontentsonce",
                () ->
                        TurnedLabGameTests
                                ::aMirroredAdvancedGeneratorWhoseCoreIsBrokenBeforeItsFirstTickDropsItsContentsOnce);
        TEST_FUNCTIONS.register(
                "amirroredadvancedgeneratorwhosesourcecellisbrokenbeforeitsfirsttickdropsitscontentsonce",
                () ->
                        TurnedLabGameTests
                                ::aMirroredAdvancedGeneratorWhoseSourceCellIsBrokenBeforeItsFirstTickDropsItsContentsOnce);
        TEST_FUNCTIONS.register(
                "amachinethataplayerplacesopensandtakesitemsatonce",
                () -> TurnedLabGameTests::aMachineThatAPlayerPlacesOpensAndTakesItemsAtOnce);
        TEST_FUNCTIONS.register(
                "amirroredprintertolddarklosespowerafterfiveseconds",
                () -> TurnedLabGameTests::aMirroredPrinterToldDarkLosesPowerAfterFiveSeconds);
        TEST_FUNCTIONS.register(
                "amirroredprintertoldliveclearsitssavedfault",
                () -> TurnedLabGameTests::aMirroredPrinterToldLiveClearsItsSavedFault);
        TEST_FUNCTIONS.register(
                "amirroredprinterdistinguishesnolinefromnoreport",
                () -> TurnedLabGameTests::aMirroredPrinterDistinguishesNoLineFromNoReport);
        TEST_FUNCTIONS.register(
                "amirroredprinterrefusesenergyuntilhandover",
                () -> TurnedLabGameTests::aMirroredPrinterRefusesEnergyUntilHandover);
        TEST_FUNCTIONS.register(
                "amirroredgeneratorkeepsanearlyhold",
                () -> TurnedLabGameTests::aMirroredGeneratorKeepsAnEarlyHold);
        TEST_FUNCTIONS.register(
                "amirroredgeneratorkeepsanearlyride",
                () -> TurnedLabGameTests::aMirroredGeneratorKeepsAnEarlyRide);
        TEST_FUNCTIONS.register(
                "earlyprinterlootatthemasterkeepspartsanddye",
                () -> TurnedLabGameTests::earlyPrinterLootAtTheMasterKeepsPartsAndDye);
        TEST_FUNCTIONS.register(
                "earlyprinterlootatthesourcekeepspartsanddye",
                () -> TurnedLabGameTests::earlyPrinterLootAtTheSourceKeepsPartsAndDye);
        TEST_FUNCTIONS.register(
                "earlygeneratorlootatthecorekeepsdyeandname",
                () -> TurnedLabGameTests::earlyGeneratorLootAtTheCoreKeepsDyeAndName);
        TEST_FUNCTIONS.register(
                "earlygeneratorlootatthesourcekeepsdyeandname",
                () -> TurnedLabGameTests::earlyGeneratorLootAtTheSourceKeepsDyeAndName);
        TEST_FUNCTIONS.register(
                "earlygeneratorlootatanothercellkeepsdyeandname",
                () -> TurnedLabGameTests::earlyGeneratorLootAtAnotherCellKeepsDyeAndName);
        TEST_FUNCTIONS.register(
                "ageneratorkeepsitspartsafterareloadofitschunks",
                () -> GeneratorAssemblyGameTests::aGeneratorKeepsItsPartsAfterAReloadOfItsChunks);
        TEST_FUNCTIONS.register(
                "anunfinishedgeneratortakesnofuelmakesnoenergyandopensnoscreen",
                () ->
                        GeneratorAssemblyGameTests
                                ::anUnfinishedGeneratorTakesNoFuelMakesNoEnergyAndOpensNoScreen);
        TEST_FUNCTIONS.register(
                "apartgoesonfromeachofthe16cells",
                () -> GeneratorAssemblyGameTests::aPartGoesOnFromEachOfThe16Cells);
        TEST_FUNCTIONS.register(
                "apartisrefusedandnotusedwhileacellisnotloaded",
                () -> GeneratorAssemblyGameTests::aPartIsRefusedAndNotUsedWhileACellIsNotLoaded);
        TEST_FUNCTIONS.register(
                "astatewithnopartsvalueiscomplete",
                () -> GeneratorAssemblyGameTests::aStateWithNoPartsValueIsComplete);
        TEST_FUNCTIONS.register(
                "awrongpartgivesthemessageandstaysinthehand",
                () -> GeneratorAssemblyGameTests::aWrongPartGivesTheMessageAndStaysInTheHand);
        TEST_FUNCTIONS.register(
                "nocellislostwhileapartgoeson",
                () -> GeneratorAssemblyGameTests::noCellIsLostWhileAPartGoesOn);
        TEST_FUNCTIONS.register(
                "theassembleditemplacesacompletegenerator",
                () -> GeneratorAssemblyGameTests::theAssembledItemPlacesACompleteGenerator);
        TEST_FUNCTIONS.register(
                "thehousingneedsthechassisandtheotherthreegooninanyorder",
                () ->
                        GeneratorAssemblyGameTests
                                ::theHousingNeedsTheChassisAndTheOtherThreeGoOnInAnyOrder);
        TEST_FUNCTIONS.register(
                "thekitholdsthefiveparts",
                () -> GeneratorAssemblyGameTests::theKitHoldsTheFiveParts);
        TEST_FUNCTIONS.register(
                "thelastpartstartsthegenerator",
                () -> GeneratorAssemblyGameTests::theLastPartStartsTheGenerator);
        TEST_FUNCTIONS.register(
                "acompletegeneratorgivesnoassembleditem",
                () -> AdvancedGeneratorBlockGameTests::aCompleteGeneratorGivesNoAssembledItem);
        TEST_FUNCTIONS.register(
                "acreativebreakgivesnopart",
                () -> AdvancedGeneratorBlockGameTests::aCreativeBreakGivesNoPart);
        TEST_FUNCTIONS.register(
                "ageneratoracrossachunkbordergiveseachplacedpartonce",
                () ->
                        AdvancedGeneratorBlockGameTests
                                ::aGeneratorAcrossAChunkBorderGivesEachPlacedPartOnce);
        TEST_FUNCTIONS.register(
                "anexplosionwithdropdecaygiveseachplacedpartonce",
                () ->
                        AdvancedGeneratorBlockGameTests
                                ::anExplosionWithDropDecayGivesEachPlacedPartOnce);
        TEST_FUNCTIONS.register(
                "aplayerbreakgiveseachplacedpartonce",
                () -> AdvancedGeneratorBlockGameTests::aPlayerBreakGivesEachPlacedPartOnce);
        TEST_FUNCTIONS.register(
                "aquestionthenaremovalgiveseachplacedpartonce",
                () ->
                        AdvancedGeneratorBlockGameTests
                                ::aQuestionThenARemovalGivesEachPlacedPartOnce);
        TEST_FUNCTIONS.register(
                "thefueldropsoncebesidetheparts",
                () -> AdvancedGeneratorBlockGameTests::theFuelDropsOnceBesideTheParts);
        TEST_FUNCTIONS.register(
                "ageneratorbuiltagainfromitsownpartshasitsdyeanditsname",
                () ->
                        AdvancedGeneratorDyeGameTests
                                ::aGeneratorBuiltAgainFromItsOwnPartsHasItsDyeAndItsName);
        TEST_FUNCTIONS.register(
                "thechassiscarriesthedyeandthename",
                () -> AdvancedGeneratorDyeGameTests::theChassisCarriesTheDyeAndTheName);
        TEST_FUNCTIONS.register(
                "anunmirroredprinterkeepsitslootatachunkedge",
                () -> TurnedLabGameTests::anUnmirroredPrinterKeepsItsLootAtAChunkEdge);
        TEST_FUNCTIONS.register(
                "anunmirroredgeneratorkeepsitslootatachunkedge",
                () -> TurnedLabGameTests::anUnmirroredGeneratorKeepsItsLootAtAChunkEdge);
        TEST_FUNCTIONS.register(
                "amirroredgeneratorpowersthelinebesideakepttrip",
                () -> TurnedLabGameTests::aMirroredGeneratorPowersTheLineBesideAKeptTrip);
        TEST_FUNCTIONS.register(
                "amirroredgeneratortripswhentherestoredlineoverloads",
                () -> TurnedLabGameTests::aMirroredGeneratorTripsWhenTheRestoredLineOverloads);
        TEST_FUNCTIONS.register(
                "achassisontherooffillsthepreviewcells",
                () -> GeneratorAssemblyGameTests::aChassisOnTheRoofFillsThePreviewCells);
        TEST_FUNCTIONS.register(
                "anidlesequencergoesdarkwhenonlyachassisremains",
                () -> GeneratorAssemblyGameTests::anIdleSequencerGoesDarkWhenOnlyAChassisRemains);
        TEST_FUNCTIONS.register(
                "anoverloadbesideachassisstillridesandtrips",
                () -> GeneratorAssemblyGameTests::anOverloadBesideAChassisStillRidesAndTrips);
        TEST_FUNCTIONS.register(
                "asparepartopensthefinishedgenerator",
                () -> GeneratorAssemblyGameTests::aSparePartOpensTheFinishedGenerator);
        TEST_FUNCTIONS.register(
                "therefusedgeneratorclickandthehoverboxnamethesamepart",
                () ->
                        GeneratorAssemblyGameTests
                                ::theRefusedGeneratorClickAndTheHoverBoxNameTheSamePart);
        TEST_FUNCTIONS.register(
                "ablockedgeneratorpartnamesnopart",
                () -> GeneratorAssemblyGameTests::aBlockedGeneratorPartNamesNoPart);
        TEST_FUNCTIONS.register(
                "thehandthatplacesandthemachineundertheaim",
                () -> PartToPlaceGameTests::theHandThatPlacesAndTheMachineUnderTheAim);
        TEST_FUNCTIONS.register(
                "nofirstpiecewheretheclickopensamenu",
                () -> PartToPlaceGameTests::noFirstPieceWhereTheClickOpensAMenu);
        TEST_FUNCTIONS.register(
                "nofirstpieceonageneratorthattakestheclick",
                () -> PartToPlaceGameTests::noFirstPieceOnAGeneratorThatTakesTheClick);
        TEST_FUNCTIONS.register(
                "apartinadventuremodeneedsitsblock",
                () -> PartToPlaceGameTests::aPartInAdventureModeNeedsItsBlock);
        TEST_FUNCTIONS.register(
                "ageneratorofoneblockgoesoneveryface",
                () -> PartToPlaceGameTests::aGeneratorOfOneBlockGoesOnEveryFace);
        TEST_FUNCTIONS.register(
                "ageneratorfitswheretheclickplacesit",
                () -> PartToPlaceGameTests::aGeneratorFitsWhereTheClickPlacesIt);
        TEST_FUNCTIONS.register(
                "afinishedmachinegoesdownincreativemodeonly",
                () -> PartToPlaceGameTests::aFinishedMachineGoesDownInCreativeModeOnly);
        TEST_FUNCTIONS.register(
                "nopartintheoffhandwhenthemainhandusestheclick",
                () -> PartToPlaceGameTests::noPartInTheOffHandWhenTheMainHandUsesTheClick);
        TEST_FUNCTIONS.register(
                "dyeandspongenamethemissinggeneratorpart",
                () -> AdvancedGeneratorDyeGameTests::dyeAndSpongeNameTheMissingGeneratorPart);
        TEST_FUNCTIONS.register(
                "aplayerwalksonabarechassisandcannotwalkintoahousing",
                () -> GeneratorShapeGameTests::aPlayerWalksOnABareChassisAndCannotWalkIntoAHousing);
        TEST_FUNCTIONS.register(
                "aplayerplacesachassiswithnoerror",
                () -> GeneratorShapeGameTests::aPlayerPlacesAChassisWithNoError);
        TEST_FUNCTIONS.register(
                "thegeneratorpushesonlyatitssockets",
                () -> PowerInteropGameTests::theGeneratorPushesOnlyAtItsSockets);
        TEST_FUNCTIONS.register(
                "anunfinishedgeneratorpushesnothing",
                () -> PowerInteropGameTests::anUnfinishedGeneratorPushesNothing);
        TEST_FUNCTIONS.register(
                "ageneratorthattickedunfinishedpushesafteritslastpart",
                () -> PowerInteropGameTests::aGeneratorThatTickedUnfinishedPushesAfterItsLastPart);
        TEST_FUNCTIONS.register(
                "abasicgeneratorstillgivesonallsides",
                () -> PowerInteropGameTests::aBasicGeneratorStillGivesOnAllSides);
        TEST_FUNCTIONS.register(
                "ahopperfuelsfromaboveandfromthefoursides",
                () -> AdvancedGeneratorBlockGameTests::aHopperFuelsFromAboveAndFromTheFourSides);
        TEST_FUNCTIONS.register(
                "acablegetsanarmatthetwosocketsandatnootherofthe40places",
                () ->
                        GeneratorSocketGameTests
                                ::aCableGetsAnArmAtTheTwoSocketsAndAtNoOtherOfThe40Places);
        TEST_FUNCTIONS.register(
                "amachineatasocketgetspower",
                () -> GeneratorSocketGameTests::aMachineAtASocketGetsPower);
        TEST_FUNCTIONS.register(
                "amachineonafacewithnosocketgetsnopower",
                () -> GeneratorSocketGameTests::aMachineOnAFaceWithNoSocketGetsNoPower);
        TEST_FUNCTIONS.register(
                "acableroundthehousingfeedsonlythroughthesocket",
                () -> GeneratorSocketGameTests::aCableRoundTheHousingFeedsOnlyThroughTheSocket);
        TEST_FUNCTIONS.register(
                "twogeneratorssidebysidearetwonetworks",
                () -> GeneratorSocketGameTests::twoGeneratorsSideBySideAreTwoNetworks);
        TEST_FUNCTIONS.register(
                "anunfinishedgeneratorisonnonetworkanditslastpartjoinsit",
                () ->
                        GeneratorSocketGameTests
                                ::anUnfinishedGeneratorIsOnNoNetworkAndItsLastPartJoinsIt);
        TEST_FUNCTIONS.register(
                "acablethatstoodatasocketgetsitsarmandpowerwiththelastpart",
                () ->
                        GeneratorSocketGameTests
                                ::aCableThatStoodAtASocketGetsItsArmAndPowerWithTheLastPart);
        TEST_FUNCTIONS.register(
                "abasicgeneratorfeedsonallsides",
                () -> GeneratorSocketGameTests::aBasicGeneratorFeedsOnAllSides);
        TEST_FUNCTIONS.register(
                "anappendedcableamergednetworkandareloadednetworkhavethelossoftheirrealway",
                () ->
                        GeneratorSocketGameTests
                                ::anAppendedCableAMergedNetworkAndAReloadedNetworkHaveTheLossOfTheirRealWay);
        TEST_FUNCTIONS.register(
                "thenetworkisthesameafterareloadofthechunk",
                () -> GeneratorSocketGameTests::theNetworkIsTheSameAfterAReloadOfTheChunk);
        TEST_FUNCTIONS.register(
                "ageneratorchecksonlythespaceofthenewpart",
                () -> GeneratorShapeGameTests::aGeneratorChecksOnlyTheSpaceOfTheNewPart);
        TEST_FUNCTIONS.register(
                "breakingageneratorsendsoneburstatthebrokencell",
                () -> GeneratorShapeGameTests::breakingAGeneratorSendsOneBurstAtTheBrokenCell);
        TEST_FUNCTIONS.register(
                "aheldgeneratorburnsnothing",
                () -> GeneratorAwayGameTests::aHeldGeneratorBurnsNothing);
        TEST_FUNCTIONS.register(
                "anunfinishedgeneratorrestartsitsclockineachtick",
                () -> GeneratorAwayGameTests::anUnfinishedGeneratorRestartsItsClockInEachTick);
        TEST_FUNCTIONS.register(
                "aswitchonsetstheclockandnotickflag",
                () -> GeneratorAwayGameTests::aSwitchOnSetsTheClockAndNoTickFlag);
        TEST_FUNCTIONS.register(
                "araisedclockkeepstheticksofanopenstart",
                () -> GeneratorAwayGameTests::aRaisedClockKeepsTheTicksOfAnOpenStart);
        TEST_FUNCTIONS.register(
                "replayedgeneratorticksequalliveticks",
                () -> GeneratorAwayGameTests::replayedGeneratorTicksEqualLiveTicks);
        TEST_FUNCTIONS.register(
                "areplaylightsthenextitem", () -> GeneratorAwayGameTests::aReplayLightsTheNextItem);
        TEST_FUNCTIONS.register(
                "theenginestartisreplayedatitsowntick",
                () -> GeneratorAwayGameTests::theEngineStartIsReplayedAtItsOwnTick);
        TEST_FUNCTIONS.register(
                "thelitchangetimeisequalafterareplay",
                () -> GeneratorAwayGameTests::theLitChangeTimeIsEqualAfterAReplay);
        TEST_FUNCTIONS.register(
                "areplayedtripclearsetsthereplayedtime",
                () -> GeneratorAwayGameTests::aReplayedTripClearSetsTheReplayedTime);
        TEST_FUNCTIONS.register(
                "ageneratorreplayissilent", () -> GeneratorAwayGameTests::aGeneratorReplayIsSilent);
        TEST_FUNCTIONS.register(
                "areplayplaysnotripandnowarning",
                () -> GeneratorAwayGameTests::aReplayPlaysNoTripAndNoWarning);
        TEST_FUNCTIONS.register(
                "areplaytellsthenetworkwhenthefuelends",
                () -> GeneratorAwayGameTests::aReplayTellsTheNetworkWhenTheFuelEnds);
        TEST_FUNCTIONS.register(
                "areplaygivesnothingtooutsidecables",
                () -> GeneratorAwayGameTests::aReplayGivesNothingToOutsideCables);
        TEST_FUNCTIONS.register(
                "passrestburnsfuelandmakesnoenergy",
                () -> GeneratorAwayGameTests::passRestBurnsFuelAndMakesNoEnergy);
        TEST_FUNCTIONS.register(
                "passrestofanoffgeneratorburnsnothing",
                () -> GeneratorAwayGameTests::passRestOfAnOffGeneratorBurnsNothing);
        TEST_FUNCTIONS.register(
                "thetickafterthefuelendsisnotatrest",
                () -> GeneratorAwayGameTests::theTickAfterTheFuelEndsIsNotAtRest);
        TEST_FUNCTIONS.register(
                "astartingengineisnotatrest",
                () -> GeneratorAwayGameTests::aStartingEngineIsNotAtRest);
        TEST_FUNCTIONS.register(
                "preparereplaytakesthehandoverofamirroredcore",
                () -> GeneratorAwayGameTests::prepareReplayTakesTheHandoverOfAMirroredCore);
        TEST_FUNCTIONS.register(
                "preparereplaywaitswhilethesourcecellisaway",
                () -> GeneratorAwayGameTests::prepareReplayWaitsWhileTheSourceCellIsAway);
        TEST_FUNCTIONS.register(
                "preparereplaywaitswhileacellisaway",
                () -> GeneratorAwayGameTests::prepareReplayWaitsWhileACellIsAway);
        TEST_FUNCTIONS.register(
                "alinewithageneratorgetsarecord",
                () -> LineRecordGameTests::aLineWithAGeneratorGetsARecord);
        TEST_FUNCTIONS.register(
                "therecordkeepsamemberwhosechunkisnotloaded",
                () -> LineRecordGameTests::theRecordKeepsAMemberWhoseChunkIsNotLoaded);
        TEST_FUNCTIONS.register(
                "amachineontwolinesgivesonerecordwithtwonetworks",
                () -> LineRecordGameTests::aMachineOnTwoLinesGivesOneRecordWithTwoNetworks);
        TEST_FUNCTIONS.register(
                "arecordcountseachpostofafenceonce",
                () -> LineRecordGameTests::aRecordCountsEachPostOfAFenceOnce);
        TEST_FUNCTIONS.register(
                "alongfencecountsthethirtypoststhatitscablepostcanpay",
                () -> LineRecordGameTests::aLongFenceCountsTheThirtyPostsThatItsCablePostCanPay);
        TEST_FUNCTIONS.register(
                "twopostsatthecablecountallpostsofalongfence",
                () -> LineRecordGameTests::twoPostsAtTheCableCountAllPostsOfALongFence);
        TEST_FUNCTIONS.register(
                "themanagersavesitsrecords", () -> LineRecordGameTests::theManagerSavesItsRecords);
        TEST_FUNCTIONS.register(
                "anunfinishedgeneratorisinnorecord",
                () -> LineRecordGameTests::anUnfinishedGeneratorIsInNoRecord);
        TEST_FUNCTIONS.register(
                "aloadedlinegetstheverdictrun",
                () -> LineRecordGameTests::aLoadedLineGetsTheVerdictRun);
        TEST_FUNCTIONS.register(
                "amachinewhosechunkdoesnottickcountsasaway",
                () -> LineRecordGameTests::aMachineWhoseChunkDoesNotTickCountsAsAway);
        TEST_FUNCTIONS.register(
                "themiddlechunkloadslastandthelinewaits",
                () -> LineRecordGameTests::theMiddleChunkLoadsLastAndTheLineWaits);
        TEST_FUNCTIONS.register(
                "acorewithacellinachunkthatisnotloadedgivesanopenend",
                () -> LineRecordGameTests::aCoreWithACellInAChunkThatIsNotLoadedGivesAnOpenEnd);
        TEST_FUNCTIONS.register(
                "asplitlinegetstheverdictdrop",
                () -> LineRecordGameTests::aSplitLineGetsTheVerdictDrop);
        TEST_FUNCTIONS.register(
                "twojoinedlinesgettheverdictdrop",
                () -> LineRecordGameTests::twoJoinedLinesGetTheVerdictDrop);
        TEST_FUNCTIONS.register(
                "arecordwithamemberthatisgonegetstheverdictdrop",
                () -> LineRecordGameTests::aRecordWithAMemberThatIsGoneGetsTheVerdictDrop);
        TEST_FUNCTIONS.register(
                "alinethatwasbuiltongetstheverdictdrop",
                () -> LineRecordGameTests::aLineThatWasBuiltOnGetsTheVerdictDrop);
        TEST_FUNCTIONS.register(
                "ageneratorthatgetsitslastpartgivestheverdictdrop",
                () -> LineRecordGameTests::aGeneratorThatGetsItsLastPartGivesTheVerdictDrop);
        TEST_FUNCTIONS.register(
                "anewblockatanoldmembersplaceowesnothing",
                () -> LineRecordGameTests::aNewBlockAtAnOldMembersPlaceOwesNothing);
        TEST_FUNCTIONS.register(
                "thetickthatcomesisrightineverydimension",
                () -> LineRecordGameTests::theTickThatComesIsRightInEveryDimension);
        TEST_FUNCTIONS.register(
                "aloosecableintoanunloadedchunkstopsnorecord",
                () -> LineRecordGameTests::aLooseCableIntoAnUnloadedChunkStopsNoRecord);
        TEST_FUNCTIONS.register(
                "anearendthatneverleftthememoryisonanetworkagain",
                () -> LineRecordGameTests::aNearEndThatNeverLeftTheMemoryIsOnANetworkAgain);
        TEST_FUNCTIONS.register(
                "atripofthirtyminuteswithcoalfortwentygivestwentyminutesofwork",
                () ->
                        AwayLineGameTests
                                ::aTripOfThirtyMinutesWithCoalForTwentyGivesTwentyMinutesOfWork);
        TEST_FUNCTIONS.register(
                "tenhoursatrestcostnomorethanthirtyminutes",
                () -> AwayLineGameTests::tenHoursAtRestCostNoMoreThanThirtyMinutes);
        TEST_FUNCTIONS.register(
                "thepowerbarsendfull", () -> AwayLineGameTests::thePowerBarsEndFull);
        TEST_FUNCTIONS.register(
                "acreativegeneratorpaysforallofthetimeaway",
                () -> AwayLineGameTests::aCreativeGeneratorPaysForAllOfTheTimeAway);
        TEST_FUNCTIONS.register(
                "thetimeawayisoninafreshworld",
                () -> AwayLineGameTests::theTimeAwayIsOnInAFreshWorld);
        TEST_FUNCTIONS.register(
                "anidlemachinegetsnotimeinwhichitwasloaded",
                () -> AwayLineGameTests::anIdleMachineGetsNoTimeInWhichItWasLoaded);
        TEST_FUNCTIONS.register(
                "asettlementtakesslices", () -> AwayLineGameTests::aSettlementTakesSlices);
        TEST_FUNCTIONS.register(
                "ahopperbetweentwoslicesmeetsarealmachine",
                () -> AwayLineGameTests::aHopperBetweenTwoSlicesMeetsARealMachine);
        TEST_FUNCTIONS.register(
                "anunloadbetweentwosliceschangesnothing",
                () -> AwayLineGameTests::anUnloadBetweenTwoSlicesChangesNothing);
        TEST_FUNCTIONS.register(
                "asavebetweentwosliceschangesnothing",
                () -> AwayLineGameTests::aSaveBetweenTwoSlicesChangesNothing);
        TEST_FUNCTIONS.register(
                "abreakbetweentwoslicesdropseachitemonce",
                () -> AwayLineGameTests::aBreakBetweenTwoSlicesDropsEachItemOnce);
        TEST_FUNCTIONS.register(
                "twentylinestaketurns", () -> AwayLineGameTests::twentyLinesTakeTurns);
        TEST_FUNCTIONS.register(
                "alinethatcostsmorethanthebudgetstillsettles",
                () -> AwayLineGameTests::aLineThatCostsMoreThanTheBudgetStillSettles);
        TEST_FUNCTIONS.register(
                "aswitchoninthewaitburnsnothingforthepast",
                () -> AwayLineGameTests::aSwitchOnInTheWaitBurnsNothingForThePast);
        TEST_FUNCTIONS.register(
                "astartclickinthewaitburnsnothingforthepast",
                () -> AwayLineGameTests::aStartClickInTheWaitBurnsNothingForThePast);
        TEST_FUNCTIONS.register(
                "reststopsbeforeageneratorcomesin",
                () -> AwayLineGameTests::restStopsBeforeAGeneratorComesIn);
        TEST_FUNCTIONS.register(
                "awaitinggeneratorgivesnothingtoacablethatpulls",
                () -> AwayLineGameTests::aWaitingGeneratorGivesNothingToACableThatPulls);
        TEST_FUNCTIONS.register(
                "therestcountswithitslastdraw",
                () -> AwayLineGameTests::theRestCountsWithItsLastDraw);
        TEST_FUNCTIONS.register(
                "thelastburningtickisnotrest",
                () -> AwayLineGameTests::theLastBurningTickIsNotRest);
        TEST_FUNCTIONS.register(
                "theresttripsthelinewhileaway",
                () -> AwayLineGameTests::theRestTripsTheLineWhileAway);
        TEST_FUNCTIONS.register(
                "fencestakewhatisleftandtripnothing",
                () -> AwayLineGameTests::fencesTakeWhatIsLeftAndTripNothing);
        TEST_FUNCTIONS.register(
                "afencecostsinthetimeawaywhatitcostsinaloadedlab",
                () -> AwayLineGameTests::aFenceCostsInTheTimeAwayWhatItCostsInALoadedLab);
        TEST_FUNCTIONS.register(
                "eachnetworkpaysitsownrememberedload",
                () -> AwayLineGameTests::eachNetworkPaysItsOwnRememberedLoad);
        TEST_FUNCTIONS.register(
                "amachinewaitswhileitsgeneratorchunkisunloaded",
                () -> AwayLineEdgeGameTests::aMachineWaitsWhileItsGeneratorChunkIsUnloaded);
        TEST_FUNCTIONS.register(
                "achunkthatstopsinsidetheticklosesnotick",
                () -> AwayLineEdgeGameTests::aChunkThatStopsInsideTheTickLosesNoTick);
        TEST_FUNCTIONS.register(
                "theprocessorchunkloadsfiveminuteslater",
                () -> AwayLineEdgeGameTests::theProcessorChunkLoadsFiveMinutesLater);
        TEST_FUNCTIONS.register(
                "thenearlabrunsonaftertwentyseconds",
                () -> AwayLineEdgeGameTests::theNearLabRunsOnAfterTwentySeconds);
        TEST_FUNCTIONS.register(
                "thefarmachinegetsnoworkforthetimethelineran",
                () -> AwayLineEdgeGameTests::theFarMachineGetsNoWorkForTheTimeTheLineRan);
        TEST_FUNCTIONS.register(
                "abehindgeneratorthatisloadedgivesnothing",
                () -> AwayLineEdgeGameTests::aBehindGeneratorThatIsLoadedGivesNothing);
        TEST_FUNCTIONS.register(
                "thehalfwiththegeneratorrunson",
                () -> AwayLineEdgeGameTests::theHalfWithTheGeneratorRunsOn);
        TEST_FUNCTIONS.register(
                "thefuelofoneoftwogeneratorsendsandthelinetrips",
                () -> AwayLineEdgeGameTests::theFuelOfOneOfTwoGeneratorsEndsAndTheLineTrips);
        TEST_FUNCTIONS.register(
                "asecondjobtripsthelinewhileaway",
                () -> AwayLineEdgeGameTests::aSecondJobTripsTheLineWhileAway);
        TEST_FUNCTIONS.register(
                "theadvancedgeneratorridesthentripswhileaway",
                () -> AwayLineEdgeGameTests::theAdvancedGeneratorRidesThenTripsWhileAway);
        TEST_FUNCTIONS.register(
                "anoffortrippedgeneratorburnsnothingforthetimeaway",
                () -> AwayLineEdgeGameTests::anOffOrTrippedGeneratorBurnsNothingForTheTimeAway);
        TEST_FUNCTIONS.register(
                "amachineontwolinesticksonce",
                () -> AwayLineEdgeGameTests::aMachineOnTwoLinesTicksOnce);
        TEST_FUNCTIONS.register(
                "amachinemovedasanitemhasnoowedtime",
                () -> AwayLineEdgeGameTests::aMachineMovedAsAnItemHasNoOwedTime);
        TEST_FUNCTIONS.register(
                "amachineonanothermodscablepausesastoday",
                () -> AwayLineEdgeGameTests::aMachineOnAnotherModsCablePausesAsToday);
        TEST_FUNCTIONS.register(
                "eggsonalinewithnogeneratorneithergrownordie",
                () -> AwayLineEdgeGameTests::eggsOnALineWithNoGeneratorNeitherGrowNorDie);
        TEST_FUNCTIONS.register(
                "amachinefedfromoutsideonadarklinepausesastoday",
                () -> AwayLineEdgeGameTests::aMachineFedFromOutsideOnADarkLinePausesAsToday);
        TEST_FUNCTIONS.register(
                "amachinefedfromoutsidecomesbackwhenitslinelights",
                () -> AwayLineEdgeGameTests::aMachineFedFromOutsideComesBackWhenItsLineLights);
        TEST_FUNCTIONS.register(
                "eggswithpowerandnoplantmatterdieasinaloadedlab",
                () -> AwayLineEdgeGameTests::eggsWithPowerAndNoPlantMatterDieAsInALoadedLab);
        TEST_FUNCTIONS.register(
                "frozentimeowesnothing", () -> AwayLineEdgeGameTests::frozenTimeOwesNothing);
        TEST_FUNCTIONS.register(
                "aclockinthefutureowesnothing",
                () -> AwayLineEdgeGameTests::aClockInTheFutureOwesNothing);
        TEST_FUNCTIONS.register(
                "twoendentriesinonetickfeedonce",
                () -> AwayLineEdgeGameTests::twoEndEntriesInOneTickFeedOnce);
        TEST_FUNCTIONS.register(
                "asavereadintoaplacedgeneratorbringsnoclock",
                () -> AwayLineEdgeGameTests::aSaveReadIntoAPlacedGeneratorBringsNoClock);
        TEST_FUNCTIONS.register(
                "alabinthenetherticksandsettles",
                () -> AwayLineEdgeGameTests::aLabInTheNetherTicksAndSettles);
        TEST_FUNCTIONS.register(
                "achangedruntimekeepstheshareofthetimeaway",
                () -> AwayLineEdgeGameTests::aChangedRunTimeKeepsTheShareOfTheTimeAway);
        TEST_FUNCTIONS.register(
                "alineofthirtymemberssettles",
                () -> AwayLineEdgeGameTests::aLineOfThirtyMembersSettles);
        TEST_FUNCTIONS.register(
                "aquiettickoftwentylinesmakesnothing",
                () -> AwayLineEdgeGameTests::aQuietTickOfTwentyLinesMakesNothing);
        TEST_FUNCTIONS.register(
                "amachinethatwasleftbehindwaitsforitsgenerator",
                () -> AwayLineBehindGameTests::aMachineThatWasLeftBehindWaitsForItsGenerator);
        TEST_FUNCTIONS.register(
                "eachhalfwithageneratorgetsitstimeaway",
                () -> AwayLineBehindGameTests::eachHalfWithAGeneratorGetsItsTimeAway);
        TEST_FUNCTIONS.register(
                "alabwithtwogeneratorssettleswholeoneachreturn",
                () -> AwayLineBehindGameTests::aLabWithTwoGeneratorsSettlesWholeOnEachReturn);
        TEST_FUNCTIONS.register(
                "alabrunsonwhenamachineistakenoffitscable",
                () -> AwayLineBehindGameTests::aLabRunsOnWhenAMachineIsTakenOffItsCable);
        TEST_FUNCTIONS.register(
                "apartleftbehindgetsthetimeofthenexttrip",
                () -> AwayLineBehindGameTests::aPartLeftBehindGetsTheTimeOfTheNextTrip);
        TEST_FUNCTIONS.register(
                "afencekeepsitspowerwhileitslinewaits",
                () -> AwayLineBehindGameTests::aFenceKeepsItsPowerWhileItsLineWaits);
        TEST_FUNCTIONS.register(
                "adarkfencestaysdarkwhileitslinewaits",
                () -> AwayLineBehindGameTests::aDarkFenceStaysDarkWhileItsLineWaits);
        TEST_FUNCTIONS.register(
                "afencekeepsitspowerwhileitsgeneratorisunloaded",
                () -> AwayLineBehindGameTests::aFenceKeepsItsPowerWhileItsGeneratorIsUnloaded);
        TEST_FUNCTIONS.register(
                "afencebesideadeadcablewithalooseendgoesdark",
                () -> AwayLineBehindGameTests::aFenceBesideADeadCableWithALooseEndGoesDark);
        TEST_FUNCTIONS.register(
                "apartleftbehindgetsitstimeafteratripthatonlystoppedthelab",
                () ->
                        AwayLineBehindGameTests
                                ::aPartLeftBehindGetsItsTimeAfterATripThatOnlyStoppedTheLab);
        TEST_FUNCTIONS.register(
                "afencewithoutitsgeneratorgoesdarkthoughitscablehasalooseend",
                () ->
                        AwayLineBehindGameTests
                                ::aFenceWithoutItsGeneratorGoesDarkThoughItsCableHasALooseEnd);
        TEST_FUNCTIONS.register(
                "alabthatwasleftbehindrunsonwithouttheother",
                () -> AwayLineBehindGameTests::aLabThatWasLeftBehindRunsOnWithoutTheOther);
        TEST_FUNCTIONS.register(
                "alabthatwasleftbehindrunsonwhentheotheristorndown",
                () -> AwayLineBehindGameTests::aLabThatWasLeftBehindRunsOnWhenTheOtherIsTornDown);
        TEST_FUNCTIONS.register(
                "amachinetakenoffitscabledoesnotwait",
                () -> AwayLineBehindGameTests::aMachineTakenOffItsCableDoesNotWait);
        TEST_FUNCTIONS.register(
                "amachinethatanothercablefeedsdoesnotwait",
                () -> AwayLineBehindGameTests::aMachineThatAnotherCableFeedsDoesNotWait);
        TEST_FUNCTIONS.register(
                "alaboutsidetheworldborderwaits",
                () -> AwayLineBehindGameTests::aLabOutsideTheWorldBorderWaits);
        TEST_FUNCTIONS.register(
                "asecondrunstartsinsideareplay",
                () -> AwayCreditGameTests::aSecondRunStartsInsideAReplay);
        TEST_FUNCTIONS.register(
                "sixtyonenewfossilsgetnoworkofthepast",
                () -> AwayCreditGameTests::sixtyOneNewFossilsGetNoWorkOfThePast);
        TEST_FUNCTIONS.register(
                "ahopperthatfillsbeforethefirsttickgivesnocredit",
                () -> AwayCreditGameTests::aHopperThatFillsBeforeTheFirstTickGivesNoCredit);
        TEST_FUNCTIONS.register(
                "ahopperthatfillsachunkthatstoppedtickinggivesnocredit",
                () -> AwayCreditGameTests::aHopperThatFillsAChunkThatStoppedTickingGivesNoCredit);
        TEST_FUNCTIONS.register(
                "anoldclockthatisraisedkeepsthecredit",
                () -> AwayCreditGameTests::anOldClockThatIsRaisedKeepsTheCredit);
        TEST_FUNCTIONS.register(
                "anewchipdoesnotspeedupthepast",
                () -> AwayCreditGameTests::aNewChipDoesNotSpeedUpThePast);
        TEST_FUNCTIONS.register(
                "newwatergetsnorunofthepast",
                () -> AwayCreditGameTests::newWaterGetsNoRunOfThePast);
        TEST_FUNCTIONS.register(
                "abuckettakeninthepastleavesroomfornewwater",
                () -> AwayCreditGameTests::aBucketTakenInThePastLeavesRoomForNewWater);
        TEST_FUNCTIONS.register(
                "abucketafterasynthesisofthepastleavesroomfornewwater",
                () -> AwayCreditGameTests::aBucketAfterASynthesisOfThePastLeavesRoomForNewWater);
        TEST_FUNCTIONS.register(
                "emptiedoutputsgivenoroomforthepast",
                () -> AwayCreditGameTests::emptiedOutputsGiveNoRoomForThePast);
        TEST_FUNCTIONS.register(
                "anoutputstackthatwastakenkeepsitsroomforthepast",
                () -> AwayCreditGameTests::anOutputStackThatWasTakenKeepsItsRoomForThePast);
        TEST_FUNCTIONS.register(
                "whatwasinthemachinekeepsitscredit",
                () -> AwayCreditGameTests::whatWasInTheMachineKeepsItsCredit);
        TEST_FUNCTIONS.register(
                "asecondloadbeforethesettlementkeepsthecredit",
                () -> AwayCreditGameTests::aSecondLoadBeforeTheSettlementKeepsTheCredit);
        TEST_FUNCTIONS.register(
                "ahopperbeforethefirstverdictandasavekeepthebaseline",
                () -> AwayCreditGameTests::aHopperBeforeTheFirstVerdictAndASaveKeepTheBaseline);
        TEST_FUNCTIONS.register(
                "anuntouchedloadsavesnocredit",
                () -> AwayCreditGameTests::anUntouchedLoadSavesNoCredit);
        TEST_FUNCTIONS.register(
                "thecreditholdsoverslices", () -> AwayCreditGameTests::theCreditHoldsOverSlices);
        TEST_FUNCTIONS.register(
                "thesecondslicegivesnoworktowhatcameback",
                () -> AwayCreditGameTests::theSecondSliceGivesNoWorkToWhatCameBack);
        TEST_FUNCTIONS.register(
                "aslotchangeafterthecommitkeepstheliverun",
                () -> AwayCreditGameTests::aSlotChangeAfterTheCommitKeepsTheLiveRun);
        TEST_FUNCTIONS.register(
                "thetestercommandgivesuptheowedtime",
                () -> AwayCreditGameTests::theTesterCommandGivesUpTheOwedTime);
        TEST_FUNCTIONS.register(
                "newcoalburnsnothingforthepast",
                () -> AwayCreditGameTests::newCoalBurnsNothingForThePast);
        TEST_FUNCTIONS.register(
                "nineneweggsgetnoincubationofthepast",
                () -> AwayCreditGameTests::nineNewEggsGetNoIncubationOfThePast);
        TEST_FUNCTIONS.register(
                "aneweggkeepsitsmarkthroughanunload",
                () -> AwayCreditGameTests::aNewEggKeepsItsMarkThroughAnUnload);
        TEST_FUNCTIONS.register(
                "aneweggkeepsitsmarkthroughasavebetweentwoslices",
                () -> AwayCreditGameTests::aNewEggKeepsItsMarkThroughASaveBetweenTwoSlices);
        TEST_FUNCTIONS.register(
                "anewbulbdoesnotspeedupthepast",
                () -> AwayCreditGameTests::aNewBulbDoesNotSpeedUpThePast);
        TEST_FUNCTIONS.register(
                "asynthesisthatstartsinthewaitgetsnoticksofthepast",
                () -> AwayCreditGameTests::aSynthesisThatStartsInTheWaitGetsNoTicksOfThePast);
        TEST_FUNCTIONS.register(
                "anewsynthesiskeepsitsmarkthroughanunload",
                () -> AwayCreditGameTests::aNewSynthesisKeepsItsMarkThroughAnUnload);
        TEST_FUNCTIONS.register(
                "anewsynthesiskeepsitsmarkthroughasavebetweentwoslices",
                () -> AwayCreditGameTests::aNewSynthesisKeepsItsMarkThroughASaveBetweenTwoSlices);
        TEST_FUNCTIONS.register(
                "asequenceandasynthesiskeeptheirowncredit",
                () -> AwayCreditGameTests::aSequenceAndASynthesisKeepTheirOwnCredit);
        TEST_FUNCTIONS.register(
                "aheldsequencestaysheldwhenitsoutputwasemptied",
                () -> AwayCreditGameTests::aHeldSequenceStaysHeldWhenItsOutputWasEmptied);
        TEST_FUNCTIONS.register(
                "aswappeddrivehasnocredit", () -> AwayCreditGameTests::aSwappedDriveHasNoCredit);
        TEST_FUNCTIONS.register(
                "aprinterwhoseeggwastakenprintsnothingofthepast",
                () -> AwayCreditGameTests::aPrinterWhoseEggWasTakenPrintsNothingOfThePast);
        TEST_FUNCTIONS.register(
                "alabthatwasawayendsasalabthatstayed",
                () -> AwayLabGameTests::aLabThatWasAwayEndsAsALabThatStayed);
        TEST_FUNCTIONS.register(
                "withafulloutputthelabstopsasaloadedlab",
                () -> AwayLabGameTests::withAFullOutputTheLabStopsAsALoadedLab);
        TEST_FUNCTIONS.register(
                "thegeneratorchunkloadsfiveminuteslater",
                () -> AwayLabGameTests::theGeneratorChunkLoadsFiveMinutesLater);
        TEST_FUNCTIONS.register(
                "tentripsofthreeminutesequaloneofthirty",
                () -> AwayLabGameTests::tenTripsOfThreeMinutesEqualOneOfThirty);
        TEST_FUNCTIONS.register(
                "asaveinthemiddlechangesnothing",
                () -> AwayLabGameTests::aSaveInTheMiddleChangesNothing);
        TEST_FUNCTIONS.register(
                "aneggwithnopowerforsixminutesisdead",
                () -> AwayLabGameTests::anEggWithNoPowerForSixMinutesIsDead);
        TEST_FUNCTIONS.register(
                "aneggwithnopowerforfourminuteslives",
                () -> AwayLabGameTests::anEggWithNoPowerForFourMinutesLives);
        TEST_FUNCTIONS.register(
                "thecostofalabwithtwomembers",
                () -> AwayLineCostGameTests::theCostOfALabWithTwoMembers);
        TEST_FUNCTIONS.register(
                "thecostofanincubatorwithnineeggs",
                () -> AwayLineCostGameTests::theCostOfAnIncubatorWithNineEggs);
        TEST_FUNCTIONS.register(
                "thecostofalineofthirtymembers",
                () -> AwayLineCostGameTests::theCostOfALineOfThirtyMembers);
        TEST_FUNCTIONS.register(
                "thecostoftwentylinesatonce",
                () -> AwayLineCostGameTests::theCostOfTwentyLinesAtOnce);
    }

    private PowerTestInit() {
        throw new AssertionError("No instances");
    }

    /**
     * Hands the blocks, block entity types and test functions to the loader's registries; the
     * NeoForge and Fabric entry points call it once, after {@code ProjectNublar.init()}.
     */
    public static void loadClass() {
        BLOCKS.register();
        BLOCK_ENTITIES.register();
        TEST_FUNCTIONS.register();
        ENVIRONMENT_TYPES.register();
    }
}
