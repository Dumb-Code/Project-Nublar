package net.dumbcode.projectnublar.gametest.power;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.Set;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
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
                "amachinestopsfivesecondsafteritsgeneratorchunkunloads",
                () -> GridMemoryGameTests::aMachineStopsFiveSecondsAfterItsGeneratorChunkUnloads);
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
                "largegeneratorbaseshiftclickstopsafteronemove",
                () -> GeneratorScreenGameTests::largeGeneratorBaseShiftClickStopsAfterOneMove);
        TEST_FUNCTIONS.register(
                "largegeneratorbaseshiftclickfillsseveralfuelslots",
                () -> GeneratorScreenGameTests::largeGeneratorBaseShiftClickFillsSeveralFuelSlots);
        TEST_FUNCTIONS.register(
                "largegeneratorbasepushestoanewcableonthenexttick",
                () -> PowerInteropGameTests::largeGeneratorBasePushesToANewCableOnTheNextTick);
        TEST_FUNCTIONS.register(
                "largegeneratoritemplacessixteencellsineachfacing",
                () ->
                        LargeGeneratorBlockGameTests
                                ::largeGeneratorItemPlacesSixteenCellsInEachFacing);
        TEST_FUNCTIONS.register(
                "largegeneratorneedsallsixteencellsfree",
                () -> LargeGeneratorBlockGameTests::largeGeneratorNeedsAllSixteenCellsFree);
        TEST_FUNCTIONS.register(
                "largegeneratorisrefusedbyanentityinanycell",
                () -> LargeGeneratorBlockGameTests::largeGeneratorIsRefusedByAnEntityInAnyCell);
        TEST_FUNCTIONS.register(
                "largegeneratorisrefusedaroundtheplayer",
                () -> LargeGeneratorBlockGameTests::largeGeneratorIsRefusedAroundThePlayer);
        TEST_FUNCTIONS.register(
                "largegeneratorisrefusedatthebuildheightandtheworldborder",
                () ->
                        LargeGeneratorBlockGameTests
                                ::largeGeneratorIsRefusedAtTheBuildHeightAndTheWorldBorder);
        TEST_FUNCTIONS.register(
                "largegeneratorbreakswholefromeachcellwithoneitemandthefuelonce",
                () ->
                        LargeGeneratorBlockGameTests
                                ::largeGeneratorBreaksWholeFromEachCellWithOneItemAndTheFuelOnce);
        TEST_FUNCTIONS.register(
                "largegeneratorcreativebreakdropsnoitembutthefuel",
                () ->
                        LargeGeneratorBlockGameTests
                                ::largeGeneratorCreativeBreakDropsNoItemButTheFuel);
        TEST_FUNCTIONS.register(
                "largegeneratorexplosiondropsatmostoneitem",
                () -> LargeGeneratorBlockGameTests::largeGeneratorExplosionDropsAtMostOneItem);
        TEST_FUNCTIONS.register(
                "largegeneratorleavesthegeneratorbesideitwhole",
                () -> LargeGeneratorBlockGameTests::largeGeneratorLeavesTheGeneratorBesideItWhole);
        TEST_FUNCTIONS.register(
                "largegeneratorcorefindsagapafteraloadandbreaksonce",
                () ->
                        LargeGeneratorBlockGameTests
                                ::largeGeneratorCoreFindsAGapAfterALoadAndBreaksOnce);
        TEST_FUNCTIONS.register(
                "largegeneratororphancellgoesatitsnextuse",
                () -> LargeGeneratorBlockGameTests::largeGeneratorOrphanCellGoesAtItsNextUse);
        TEST_FUNCTIONS.register(
                "largegeneratortakesfuelfromahopperonapartcell",
                () -> LargeGeneratorBlockGameTests::largeGeneratorTakesFuelFromAHopperOnAPartCell);
        TEST_FUNCTIONS.register(
                "largegeneratorpartgivesnoslotwithoutaloadedcore",
                () ->
                        LargeGeneratorBlockGameTests
                                ::largeGeneratorPartGivesNoSlotWithoutALoadedCore);
        TEST_FUNCTIONS.register(
                "largegeneratorgivesenergythroughapartcell",
                () -> LargeGeneratorBlockGameTests::largeGeneratorGivesEnergyThroughAPartCell);
        TEST_FUNCTIONS.register(
                "largegeneratorjoinsonenetworkwithonesourcefromanycell",
                () ->
                        LargeGeneratorBlockGameTests
                                ::largeGeneratorJoinsOneNetworkWithOneSourceFromAnyCell);
        TEST_FUNCTIONS.register(
                "largegeneratorgetsthelongconduitarmatanycell",
                () -> LargeGeneratorBlockGameTests::largeGeneratorGetsTheLongConduitArmAtAnyCell);
        TEST_FUNCTIONS.register(
                "largegeneratorgivesnocomparatorsignal",
                () -> LargeGeneratorBlockGameTests::largeGeneratorGivesNoComparatorSignal);
        TEST_FUNCTIONS.register(
                "largegeneratorpartshowsthecoreshoverlines",
                () -> LargeGeneratorBlockGameTests::largeGeneratorPartShowsTheCoresHoverLines);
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
    }
}
