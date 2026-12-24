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
        TEST_FUNCTIONS.register(
                "largegeneratorstartsoff",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorStartsOff);
        TEST_FUNCTIONS.register(
                "largegeneratorpumpclickstartsitattick63",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorPumpClickStartsItAtTick63);
        TEST_FUNCTIONS.register(
                "largegeneratorignoresaclickwhilestarting",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorIgnoresAClickWhileStarting);
        TEST_FUNCTIONS.register(
                "largegeneratorsecondclickswitchesitoff",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorSecondClickSwitchesItOff);
        TEST_FUNCTIONS.register(
                "largegeneratorignoresaclickintheoffstroke",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorIgnoresAClickInTheOffStroke);
        TEST_FUNCTIONS.register(
                "largegeneratorsneakclickpumps",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorSneakClickPumps);
        TEST_FUNCTIONS.register(
                "largegeneratorkeepseachstateacrossareload",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorKeepsEachStateAcrossAReload);
        TEST_FUNCTIONS.register(
                "largegeneratorendsasavedstartatitsowntick",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorEndsASavedStartAtItsOwnTick);
        TEST_FUNCTIONS.register(
                "largegeneratorupdatetagservesafreshclient",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorUpdateTagServesAFreshClient);
        TEST_FUNCTIONS.register(
                "largegeneratorsyncsastateedgeonceatthenexttick",
                () ->
                        LargeGeneratorBreakerGameTests
                                ::largeGeneratorSyncsAStateEdgeOnceAtTheNextTick);
        TEST_FUNCTIONS.register(
                "largegeneratormakes800fepertick",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorMakes800FePerTick);
        TEST_FUNCTIONS.register(
                "largegeneratorburnsonecoalfor3200ticks",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorBurnsOneCoalFor3200Ticks);
        TEST_FUNCTIONS.register(
                "largegeneratorbufferstopsat80000",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorBufferStopsAt80000);
        TEST_FUNCTIONS.register(
                "largegeneratorburnsitsslotsinreadingorder",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorBurnsItsSlotsInReadingOrder);
        TEST_FUNCTIONS.register(
                "largegeneratortimeawayburnsfuelandmakesnoenergy",
                () ->
                        LargeGeneratorBreakerGameTests
                                ::largeGeneratorTimeAwayBurnsFuelAndMakesNoEnergy);
        TEST_FUNCTIONS.register(
                "largegeneratoremptyslotleavesnofuelkey",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorEmptySlotLeavesNoFuelKey);
        TEST_FUNCTIONS.register(
                "largegeneratorruns80postsandridesat81",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorRuns80PostsAndRidesAt81);
        TEST_FUNCTIONS.register(
                "largegeneratorpays396feedsthentrips",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorPays396FeedsThenTrips);
        TEST_FUNCTIONS.register(
                "largegeneratorstaystrippeduntiltwopumpclicks",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorStaysTrippedUntilTwoPumpClicks);
        TEST_FUNCTIONS.register(
                "largegeneratordoesnottripwhentheloadfallsintime",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorDoesNotTripWhenTheLoadFallsInTime);
        TEST_FUNCTIONS.register(
                "largegeneratordropsitsrideflagwhenthenetworkisbuiltagain",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorDropsItsRideFlagWhenTheNetworkIsBuiltAgain);
        TEST_FUNCTIONS.register(
                "largegeneratorridefollowsarisingload",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorRideFollowsARisingLoad);
        TEST_FUNCTIONS.register(
                "largegeneratorridelastswhiletheconsumerstakelittle",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorRideLastsWhileTheConsumersTakeLittle);
        TEST_FUNCTIONS.register(
                "largegeneratorsyncsitsenergyevery4ticksonaride",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorSyncsItsEnergyEvery4TicksOnARide);
        TEST_FUNCTIONS.register(
                "largegeneratordoorandmenuagreeonthestoredenergy",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorDoorAndMenuAgreeOnTheStoredEnergy);
        TEST_FUNCTIONS.register(
                "largegeneratorextrasequaltheneedwithtworiders",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorExtrasEqualTheNeedWithTwoRiders);
        TEST_FUNCTIONS.register(
                "largegeneratorridegivesnoextratoanoutsidecable",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorRideGivesNoExtraToAnOutsideCable);
        TEST_FUNCTIONS.register(
                "largegeneratorandbasicpay1000and200andtriptogether",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorAndBasicPay1000And200AndTripTogether);
        TEST_FUNCTIONS.register(
                "largegeneratorriderwithoutfuelgivesnoreserveandshowsnofuel",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorRiderWithoutFuelGivesNoReserveAndShowsNoFuel);
        TEST_FUNCTIONS.register(
                "largegeneratordoesnottripattheendofitsfuel",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorDoesNotTripAtTheEndOfItsFuel);
        TEST_FUNCTIONS.register(
                "largegeneratorthatisoffisnottrippedanditsbufferisheld",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorThatIsOffIsNotTrippedAndItsBufferIsHeld);
        TEST_FUNCTIONS.register(
                "largegeneratorthatstartsjoinsatrippednetwork",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorThatStartsJoinsATrippedNetwork);
        TEST_FUNCTIONS.register(
                "largegeneratorridesanoverloadinitspoweronshow",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorRidesAnOverloadInItsPowerOnShow);
        TEST_FUNCTIONS.register(
                "largegeneratorreloadinaridedecidesagain",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorReloadInARideDecidesAgain);
        TEST_FUNCTIONS.register(
                "largegeneratorcreativekeepsthenetworkpowered",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorCreativeKeepsTheNetworkPowered);
        TEST_FUNCTIONS.register(
                "largegeneratortripsdisabledduringridesharessupply",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorTripsDisabledDuringRideSharesSupply);
        TEST_FUNCTIONS.register(
                "largegeneratorridepaysforcopperandgold",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorRidePaysForCopperAndGold);
        TEST_FUNCTIONS.register(
                "largegeneratortripkeepsitslinepriceuntilanothersourcejoins",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorTripKeepsItsLinePriceUntilAnotherSourceJoins);
        TEST_FUNCTIONS.register(
                "largegeneratorsmallreservetripswithoutpaying",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorSmallReserveTripsWithoutPaying);
        TEST_FUNCTIONS.register(
                "largegeneratorkepttripletsanotherride",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorKeptTripLetsAnotherRide);
        TEST_FUNCTIONS.register(
                "largegeneratorkepttripholdsanoffneighbour",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorKeptTripHoldsAnOffNeighbour);
        TEST_FUNCTIONS.register(
                "largegeneratorjoinsatrippedbasicandtripsatonce",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorJoinsATrippedBasicAndTripsAtOnce);
        TEST_FUNCTIONS.register(
                "largegeneratoroffbufferdelaysreserveuse",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorOffBufferDelaysReserveUse);
        TEST_FUNCTIONS.register(
                "largegeneratorstoppedriderdrainsalone",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorStoppedRiderDrainsAlone);
        TEST_FUNCTIONS.register(
                "largegeneratorstoppedriderisheldbythebasic",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorStoppedRiderIsHeldByTheBasic);
        TEST_FUNCTIONS.register(
                "largegeneratorsecondstartendstheride",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorSecondStartEndsTheRide);
        TEST_FUNCTIONS.register(
                "largegeneratorsharedconsumerstayspowered",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorSharedConsumerStaysPowered);
        TEST_FUNCTIONS.register(
                "largegeneratorrideendswithnotriponanopennetwork",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorRideEndsWithNoTripOnAnOpenNetwork);
        TEST_FUNCTIONS.register(
                "largegeneratorridewaitsingridmemory",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorRideWaitsInGridMemory);
        TEST_FUNCTIONS.register(
                "largegeneratorquietmixedgridkeepsitspathsandsums",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::largeGeneratorQuietMixedGridKeepsItsPathsAndSums);
        TEST_FUNCTIONS.register(
                "largegeneratorrepairsfutureoffclocks",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorRepairsFutureOffClocks);
        TEST_FUNCTIONS.register(
                "largegeneratorrepairsfuturestartingclocks",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorRepairsFutureStartingClocks);
        TEST_FUNCTIONS.register(
                "largegeneratoropensitsownmenubesidethepump",
                () -> LargeGeneratorMenuGameTests::largeGeneratorOpensItsOwnMenuBesideThePump);
        TEST_FUNCTIONS.register(
                "largegeneratormenuhas26dataslotsonbothsides",
                () -> LargeGeneratorMenuGameTests::largeGeneratorMenuHas26DataSlotsOnBothSides);
        TEST_FUNCTIONS.register(
                "largegeneratormenubuttonpumps",
                () -> LargeGeneratorMenuGameTests::largeGeneratorMenuButtonPumps);
        TEST_FUNCTIONS.register(
                "largegeneratormenumovesfuelwithshiftclickandrefusesstone",
                () ->
                        LargeGeneratorMenuGameTests
                                ::largeGeneratorMenuMovesFuelWithShiftClickAndRefusesStone);
        TEST_FUNCTIONS.register(
                "largegeneratormenushowsvaluesabove65535",
                () -> LargeGeneratorMenuGameTests::largeGeneratorMenuShowsValuesAbove65535);
        TEST_FUNCTIONS.register(
                "largegeneratormenushowsthehold",
                () -> LargeGeneratorMenuGameTests::largeGeneratorMenuShowsTheHold);
        TEST_FUNCTIONS.register(
                "largegeneratormenufueltimeusestheserversfactor",
                () -> LargeGeneratorMenuGameTests::largeGeneratorMenuFuelTimeUsesTheServersFactor);
        TEST_FUNCTIONS.register(
                "largegeneratorplaysitsownsoundeventsatitscentre",
                () -> LargeGeneratorMenuGameTests::largeGeneratorPlaysItsOwnSoundEventsAtItsCentre);
        TEST_FUNCTIONS.register(
                "largegeneratorcraftsinagrid",
                () -> LargeGeneratorRecipeGameTests::largeGeneratorCraftsInAGrid);
        TEST_FUNCTIONS.register(
                "largegeneratortakesadyeandusesone",
                () -> LargeGeneratorDyeGameTests::largeGeneratorTakesADyeAndUsesOne);
        TEST_FUNCTIONS.register(
                "largegeneratorsamecolourusesnodye",
                () -> LargeGeneratorDyeGameTests::largeGeneratorSameColourUsesNoDye);
        TEST_FUNCTIONS.register(
                "largegeneratorcreativeplayerkeepsthedye",
                () -> LargeGeneratorDyeGameTests::largeGeneratorCreativePlayerKeepsTheDye);
        TEST_FUNCTIONS.register(
                "largegeneratoradventureplayerchangesnothing",
                () -> LargeGeneratorDyeGameTests::largeGeneratorAdventurePlayerChangesNothing);
        TEST_FUNCTIONS.register(
                "largegeneratorlockrefusesthedye",
                () -> LargeGeneratorDyeGameTests::largeGeneratorLockRefusesTheDye);
        TEST_FUNCTIONS.register(
                "largegeneratordyeonthepumpdoesnotswitchit",
                () -> LargeGeneratorDyeGameTests::largeGeneratorDyeOnThePumpDoesNotSwitchIt);
        TEST_FUNCTIONS.register(
                "largegeneratordyeonanycellcoloursthecore",
                () -> LargeGeneratorDyeGameTests::largeGeneratorDyeOnAnyCellColoursTheCore);
        TEST_FUNCTIONS.register(
                "largegeneratordyeopensnomenu",
                () -> LargeGeneratorDyeGameTests::largeGeneratorDyeOpensNoMenu);
        TEST_FUNCTIONS.register(
                "largegeneratorwetspongeclearsthecolourandstayswet",
                () ->
                        LargeGeneratorDyeGameTests
                                ::largeGeneratorWetSpongeClearsTheColourAndStaysWet);
        TEST_FUNCTIONS.register(
                "largegeneratorkeepsitscolouracrossareload",
                () -> LargeGeneratorDyeGameTests::largeGeneratorKeepsItsColourAcrossAReload);
        TEST_FUNCTIONS.register(
                "largegeneratorcolourisintheupdatetagandclearsthere",
                () ->
                        LargeGeneratorDyeGameTests
                                ::largeGeneratorColourIsInTheUpdateTagAndClearsThere);
        TEST_FUNCTIONS.register(
                "largegeneratordyeleavesthecreativegeneratoralone",
                () -> LargeGeneratorDyeGameTests::largeGeneratorDyeLeavesTheCreativeGeneratorAlone);
        TEST_FUNCTIONS.register(
                "largegeneratorstartsonthedirectline",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorStartsOnTheDirectLine);
        TEST_FUNCTIONS.register(
                "largegeneratortripsonstartabove800",
                () -> LargeGeneratorOverloadGameTests::largeGeneratorTripsOnStartAbove800);
        TEST_FUNCTIONS.register(
                "largegeneratorshowschargebeforefirsttick",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorShowsChargeBeforeFirstTick);
        TEST_FUNCTIONS.register(
                "largegeneratorhoveruseshours",
                () -> LargeGeneratorBreakerGameTests::largeGeneratorHoverUsesHours);
        TEST_FUNCTIONS.register(
                "waterandlavaleaveeverylabblockstanding",
                () -> SolidBlockReloadGameTests::waterAndLavaLeaveEveryLabBlockStanding);
        TEST_FUNCTIONS.register(
                "largegeneratordropqueryalonechangesnothing",
                () -> LargeGeneratorBlockGameTests::aQuestionForTheDropsAloneChangesNothing);
        TEST_FUNCTIONS.register(
                "adyedlargegeneratorinanexplosionstilldropsexactlyoneitemwithitsdye",
                () ->
                        LargeGeneratorDyeGameTests
                                ::aDyedLargeGeneratorInAnExplosionStillDropsExactlyOneItemWithItsDye);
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
                "onefulllargegeneratorat1000feshows20secondsatthestart10after200ticksandtripsafter396",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::oneFullLargeGeneratorAt1000FeShows20SecondsAtTheStart10After200TicksAndTripsAfter396);
        TEST_FUNCTIONS.register(
                "twogeneratorsshowtheircommontime",
                () -> LargeGeneratorOverloadGameTests::twoGeneratorsShowTheirCommonTime);
        TEST_FUNCTIONS.register(
                "whentheloadfallsbelowthesupplythetextgoes",
                () -> LargeGeneratorOverloadGameTests::whenTheLoadFallsBelowTheSupplyTheTextGoes);
        TEST_FUNCTIONS.register(
                "asteadyloadsyncsthetriptimeonce",
                () -> LargeGeneratorOverloadGameTests::aSteadyLoadSyncsTheTripTimeOnce);
        TEST_FUNCTIONS.register(
                "adeficitof1feshowsmorethan32767secondsonthescreenandinthehoverbox",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::aDeficitOf1FeShowsMoreThan32767SecondsOnTheScreenAndInTheHoverBox);
        TEST_FUNCTIONS.register(
                "thehoverlineskeychangeswitheachshownsecond",
                () -> LargeGeneratorOverloadGameTests::theHoverLinesKeyChangesWithEachShownSecond);
        TEST_FUNCTIONS.register(
                "achangedloadmovesthetriptimeonboththescreenandthehoverbox",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::aChangedLoadMovesTheTripTimeOnBothTheScreenAndTheHoverBox);
        TEST_FUNCTIONS.register(
                "thewarningplayswithinonetickandthenevery50ticks",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::theWarningPlaysWithinOneTickAndThenEvery50Ticks);
        TEST_FUNCTIONS.register(
                "thebreakerplaysonceatthetrip",
                () -> LargeGeneratorOverloadGameTests::theBreakerPlaysOnceAtTheTrip);
        TEST_FUNCTIONS.register(
                "aloadthatdropsearlygivesnobreaker",
                () -> LargeGeneratorOverloadGameTests::aLoadThatDropsEarlyGivesNoBreaker);
        TEST_FUNCTIONS.register(
                "analmostemptyreservegivesthebreakerwithnowarningfirst",
                () ->
                        LargeGeneratorOverloadGameTests
                                ::anAlmostEmptyReserveGivesTheBreakerWithNoWarningFirst);
        TEST_FUNCTIONS.register(
                "theendofthefuelgivesneither",
                () -> LargeGeneratorOverloadGameTests::theEndOfTheFuelGivesNeither);
        TEST_FUNCTIONS.register(
                "aswitchedoffgeneratorofaridinglinegivesnowarning",
                () ->
                        LargeGeneratorOverloadGameTests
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
                "amirroredlargegeneratorwhosecoreisbrokenbeforeitsfirsttickdropsitscontentsonce",
                () ->
                        TurnedLabGameTests
                                ::aMirroredLargeGeneratorWhoseCoreIsBrokenBeforeItsFirstTickDropsItsContentsOnce);
        TEST_FUNCTIONS.register(
                "amirroredlargegeneratorwhosesourcecellisbrokenbeforeitsfirsttickdropsitscontentsonce",
                () ->
                        TurnedLabGameTests
                                ::aMirroredLargeGeneratorWhoseSourceCellIsBrokenBeforeItsFirstTickDropsItsContentsOnce);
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
                () -> LargeGeneratorBlockGameTests::aCompleteGeneratorGivesNoAssembledItem);
        TEST_FUNCTIONS.register(
                "acreativebreakgivesnopart",
                () -> LargeGeneratorBlockGameTests::aCreativeBreakGivesNoPart);
        TEST_FUNCTIONS.register(
                "ageneratoracrossachunkbordergiveseachplacedpartonce",
                () ->
                        LargeGeneratorBlockGameTests
                                ::aGeneratorAcrossAChunkBorderGivesEachPlacedPartOnce);
        TEST_FUNCTIONS.register(
                "anexplosionwithdropdecaygiveseachplacedpartonce",
                () ->
                        LargeGeneratorBlockGameTests
                                ::anExplosionWithDropDecayGivesEachPlacedPartOnce);
        TEST_FUNCTIONS.register(
                "aplayerbreakgiveseachplacedpartonce",
                () -> LargeGeneratorBlockGameTests::aPlayerBreakGivesEachPlacedPartOnce);
        TEST_FUNCTIONS.register(
                "aquestionthenaremovalgiveseachplacedpartonce",
                () -> LargeGeneratorBlockGameTests::aQuestionThenARemovalGivesEachPlacedPartOnce);
        TEST_FUNCTIONS.register(
                "thefueldropsoncebesidetheparts",
                () -> LargeGeneratorBlockGameTests::theFuelDropsOnceBesideTheParts);
        TEST_FUNCTIONS.register(
                "ageneratorbuiltagainfromitsownpartshasitsdyeanditsname",
                () ->
                        LargeGeneratorDyeGameTests
                                ::aGeneratorBuiltAgainFromItsOwnPartsHasItsDyeAndItsName);
        TEST_FUNCTIONS.register(
                "thechassiscarriesthedyeandthename",
                () -> LargeGeneratorDyeGameTests::theChassisCarriesTheDyeAndTheName);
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
                "dyeandspongenamethemissinggeneratorpart",
                () -> LargeGeneratorDyeGameTests::dyeAndSpongeNameTheMissingGeneratorPart);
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
                () -> LargeGeneratorBlockGameTests::aHopperFuelsFromAboveAndFromTheFourSides);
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
        TEST_FUNCTIONS.register("ageneratorchecksonlythespaceofthenewpart",
                () -> GeneratorShapeGameTests::aGeneratorChecksOnlyTheSpaceOfTheNewPart);
        TEST_FUNCTIONS.register("breakingageneratorsendsoneburstatthebrokencell",
                () -> GeneratorShapeGameTests::breakingAGeneratorSendsOneBurstAtTheBrokenCell);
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
