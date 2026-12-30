package net.dumbcode.projectnublar.gametest.gene;

import dev.architectury.registry.registries.DeferredRegister;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMenu.ColourButton;
import net.dumbcode.projectnublar.gametest.machine.PacketGateGameTests;
import net.dumbcode.projectnublar.network.NublarPayloads;
import net.dumbcode.projectnublar.network.c2s.ColourButtonPayload;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;

/**
 * Registers the GameTest functions of this package (the gene data sync, the stat rebuild with an
 * empty gene table, the edit check and the colour buttons and presets) with a register of its own,
 * as {@code PowerTestInit} does for lab power and for the same reason: see the package note. A test
 * function's id is its method name in lower case, as in {@code GameTestInit}.
 */
public final class GeneTestInit {
    /** The test functions of this package, one per GameTest body. */
    public static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
            DeferredRegister.create(Constants.MODID, Registries.TEST_FUNCTION);

    static {
        TEST_FUNCTIONS.register(
                "thesyncnameseverygeneoftheserver",
                () -> GeneDataGameTests::theSyncNamesEveryGeneOfTheServer);
        TEST_FUNCTIONS.register(
                "asyncneverreplacesthegenesofitsownserver",
                () -> GeneDataGameTests::aSyncNeverReplacesTheGenesOfItsOwnServer);
        // The stat rebuild with no gene data (F1.5 Task 6, fix round 1).
        TEST_FUNCTIONS.register(
                "anemptygenetablestillgivesthespeciesstatsandsize",
                () -> EmptyGeneTableGameTests::anEmptyGeneTableStillGivesTheSpeciesStatsAndSize);
        // The server's check of the edit packet (F1.5 Task 10).
        TEST_FUNCTIONS.register(
                "aforgededitleavesthegenomeunchanged",
                () -> EditCheckGameTests::aForgedEditLeavesTheGenomeUnchanged);
        TEST_FUNCTIONS.register(
                "anacceptededitisstoredwiththedrivesid",
                () -> EditCheckGameTests::anAcceptedEditIsStoredWithTheDrivesId);
        TEST_FUNCTIONS.register(
                "apacketwithnoopenmenuisignored",
                () -> EditCheckGameTests::aPacketWithNoOpenMenuIsIgnored);
        TEST_FUNCTIONS.register(
                "onlyaclickmakesagenderpicksure",
                () -> EditCheckGameTests::onlyAClickMakesAGenderPickSure);
        // A sure gender needs an edit slot of its own (F1.4d).
        TEST_FUNCTIONS.register(
                "asuregenderalwayshasaneditslotthroughrandomedits",
                () -> EditCheckGameTests::aSureGenderAlwaysHasAnEditSlotThroughRandomEdits);
        // The colour buttons and presets on the server (F1.5 Task 11).
        TEST_FUNCTIONS.register(
                "anaturalrollleavesthegenomeunchanged",
                () -> ColourButtonGameTests::aNaturalRollLeavesTheGenomeUnchanged);
        TEST_FUNCTIONS.register(
                "arollwiththecolourgenelockedisrefused",
                () -> ColourButtonGameTests::aRollWithTheColourGeneLockedIsRefused);
        TEST_FUNCTIONS.register(
                "resetgivesthespeciesdefault",
                () -> ColourButtonGameTests::resetGivesTheSpeciesDefault);
        TEST_FUNCTIONS.register(
                "asavedpresetisonthedriveunderitsspecies",
                () -> ColourButtonGameTests::aSavedPresetIsOnTheDriveUnderItsSpecies);
        TEST_FUNCTIONS.register(
                "asavedpresetleavesthegenomeunchanged",
                () -> ColourButtonGameTests::aSavedPresetLeavesTheGenomeUnchanged);
        TEST_FUNCTIONS.register(
                "apresetwiththecolourgenelockedisrefused",
                () -> ColourButtonGameTests::aPresetWithTheColourGeneLockedIsRefused);
        TEST_FUNCTIONS.register(
                "acopieddrivehasthesamepresets",
                () -> ColourButtonGameTests::aCopiedDriveHasTheSamePresets);
        // A refused edit syncs the genome again (F1.5 Task 15, fix round 1).
        TEST_FUNCTIONS.register(
                "arefusededitsyncsthegenomeagain",
                () -> EditCheckGameTests::aRefusedEditSyncsTheGenomeAgain);
        // From the checked edit to the hatched animal (F1.5 Task 22).
        TEST_FUNCTIONS.register(
                "aneditedgenomereachesthehatchedanimal",
                () -> EditCheckGameTests::anEditedGenomeReachesTheHatchedAnimal);
        TEST_FUNCTIONS.register(
                "everycontrolroundtripsthroughtheserver",
                () -> EditCheckGameTests::everyControlRoundTripsThroughTheServer);
        TEST_FUNCTIONS.register(
                "arefusededitkeepsthelastacceptedgenome",
                () -> EditCheckGameTests::aRefusedEditKeepsTheLastAcceptedGenome);
        TEST_FUNCTIONS.register(
                "thehatchcountopensaneditslot",
                () -> EditCheckGameTests::theHatchCountOpensAnEditSlot);
        TEST_FUNCTIONS.register(
                "aphenotypepickreachesthesavedhatchling",
                () -> EditCheckGameTests::aPhenotypePickReachesTheSavedHatchling);
        // The default base of an untouched Sequencer (the lead's bug of 2026-12-13).
        TEST_FUNCTIONS.register(
                "begingivesanuntouchedsequenceritsfirstdinosaur",
                () -> EditCheckGameTests::beginGivesAnUntouchedSequencerItsFirstDinosaur);
        // Begin refuses Edit data with no dinosaur base; the base pick (review of 0d89ed8c).
        TEST_FUNCTIONS.register(
                "beginrefusesagenomewithnodinosaurbase",
                () -> EditCheckGameTests::beginRefusesAGenomeWithNoDinosaurBase);
        TEST_FUNCTIONS.register(
                "abasepicktakestheselectiononlywhilethegenomehasnone",
                () -> EditCheckGameTests::aBasePickTakesTheSelectionOnlyWhileTheGenomeHasNone);
        TEST_FUNCTIONS.register(
                "beginprintsthegenomeofthedriveintheslot",
                () -> EditCheckGameTests::beginPrintsTheGenomeOfTheDriveInTheSlot);
        TEST_FUNCTIONS.register(
                "beginkeepsavalidlayerpick", () -> EditCheckGameTests::beginKeepsAValidLayerPick);
        // A donor's swatch colours follow its variant (F1.4d A9d).
        TEST_FUNCTIONS.register(
                "aswatchofthedonorsownvariantisaccepted",
                () -> EditCheckGameTests::aSwatchOfTheDonorsOwnVariantIsAccepted);
        TEST_FUNCTIONS.register(
                "aswatchonlyanothervarianthasisrefused",
                () -> EditCheckGameTests::aSwatchOnlyAnotherVariantHasIsRefused);
        // The base keeps its least share of the mix (F1.5b Task 1).
        TEST_FUNCTIONS.register(
                "aforgedmixbelowthebasefloorisrefused",
                () -> EditCheckGameTests::aForgedMixBelowTheBaseFloorIsRefused);
        // The tester commands machine finish and drive (F1.4d A5).
        TEST_FUNCTIONS.register(
                "finishendsaprocessorrun", () -> MachineFinishGameTests::finishEndsAProcessorRun);
        TEST_FUNCTIONS.register(
                "finishendsasequencingrun", () -> MachineFinishGameTests::finishEndsASequencingRun);
        TEST_FUNCTIONS.register(
                "finishendsasynthesisrun", () -> MachineFinishGameTests::finishEndsASynthesisRun);
        TEST_FUNCTIONS.register(
                "finishsavesarunwithnopower",
                () -> MachineFinishGameTests::finishSavesARunWithNoPower);
        TEST_FUNCTIONS.register(
                "finishendsaneggprint", () -> MachineFinishGameTests::finishEndsAnEggPrint);
        TEST_FUNCTIONS.register(
                "finishhatchestheegginsight",
                () -> MachineFinishGameTests::finishHatchesTheEggInSight);
        TEST_FUNCTIONS.register(
                "finishmakesanincubatedeggatonce",
                () -> MachineFinishGameTests::finishMakesAnIncubatedEggAtOnce);
        TEST_FUNCTIONS.register(
                "finishonaprocessorpartfindsitsmaster",
                () -> MachineFinishGameTests::finishOnAProcessorPartFindsItsMaster);
        TEST_FUNCTIONS.register(
                "finishonaneggprinterpartfindsitscore",
                () -> MachineFinishGameTests::finishOnAnEggPrinterPartFindsItsCore);
        TEST_FUNCTIONS.register(
                "finishonanincubatorpartfindsitscore",
                () -> MachineFinishGameTests::finishOnAnIncubatorPartFindsItsCore);
        TEST_FUNCTIONS.register(
                "finishchangesnothingonanidlemachine",
                () -> MachineFinishGameTests::finishChangesNothingOnAnIdleMachine);
        TEST_FUNCTIONS.register(
                "thedriveopenseveryedit", () -> TesterDriveGameTests::theDriveOpensEveryEdit);
        // The genome at the end of an incubation (F1.8 Task 10).
        TEST_FUNCTIONS.register(
                "afinishedincubatoreggkeepsitsgenomeanditshiddencolours",
                () ->
                        IncubatorGenomeGameTests
                                ::aFinishedIncubatorEggKeepsItsGenomeAndItsHiddenColours);
        TEST_FUNCTIONS.register(
                "aforcedfailureleavesacrackedartificialeggatitsspot",
                () -> IncubatorGenomeGameTests::aForcedFailureLeavesACrackedArtificialEggAtItsSpot);
        TEST_FUNCTIONS.register(
                "arolloverthechancegivestheincubatedegg",
                () -> IncubatorGenomeGameTests::aRollOverTheChanceGivesTheIncubatedEgg);
        TEST_FUNCTIONS.register(
                "aneggofacleangenomeneverfails",
                () -> IncubatorGenomeGameTests::anEggOfACleanGenomeNeverFails);
        // The horn picks of the Triceratops (F1.5b Task 6).
        TEST_FUNCTIONS.register(
                "thehatchedtriceratopshasthepickedhorns",
                () -> HornLookGameTests::theHatchedTriceratopsHasThePickedHorns);
        TEST_FUNCTIONS.register(
                "aparasaurolophusgrowsupwiththecrestofitsfossils",
                () -> CrestLookGameTests::aParasaurolophusGrowsUpWithTheCrestOfItsFossils);
        TEST_FUNCTIONS.register(
                "asummonedparasaurolophushasthesizeandtheyoungofitscrest",
                () -> CrestLookGameTests::aSummonedParasaurolophusHasTheSizeAndTheYoungOfItsCrest);
        // The tint that a donor gives by itself (F1.5b Task 9, D878).
        TEST_FUNCTIONS.register(
                "ahalfdonorshiftsmorethanatenthandaplayercolourstays",
                () -> DonorTintGameTests::aHalfDonorShiftsMoreThanATenthAndAPlayerColourStays);
        TEST_FUNCTIONS.register(
                "thesyringetabhasonlydinosaursanddonors",
                () -> SyringeTabGameTests::theSyringeTabHasOnlyDinosaursAndDonors);
        // The Edit tab's view and the answer to each request (F1.5b Task 16, D927).
        TEST_FUNCTIONS.register(
                "awishofanoldversionisrefusedandgetstheview",
                () -> EditViewGameTests::aWishOfAnOldVersionIsRefusedAndGetsTheView);
        TEST_FUNCTIONS.register(
                "astalerefusalsyncsthegenomeandtheretryisstored",
                () -> EditViewGameTests::aStaleRefusalSyncsTheGenomeAndTheRetryIsStored);
        TEST_FUNCTIONS.register(
                "awishofanotherdriveisrefusedalsoonthenewview",
                () -> EditViewGameTests::aWishOfAnotherDriveIsRefusedAlsoOnTheNewView);
        TEST_FUNCTIONS.register(
                "apresetofanoldversionisrefused",
                () -> EditViewGameTests::aPresetOfAnOldVersionIsRefused);
        TEST_FUNCTIONS.register(
                "twoeditsinarowbothpass", () -> EditViewGameTests::twoEditsInARowBothPass);
        TEST_FUNCTIONS.register(
                "otherdrivedataraisetheversion",
                () -> EditViewGameTests::otherDriveDataRaiseTheVersion);
        TEST_FUNCTIONS.register(
                "thesequencersowndrivewritesdonot",
                () -> EditViewGameTests::theSequencersOwnDriveWritesDoNot);
        TEST_FUNCTIONS.register(
                "adatareloadandaconfigreloadraiseit",
                () -> EditViewGameTests::aDataReloadAndAConfigReloadRaiseIt);
        TEST_FUNCTIONS.register(
                "theanswergoestothesenderonly",
                () -> EditViewGameTests::theAnswerGoesToTheSenderOnly);
        TEST_FUNCTIONS.register(
                "oftwoplayersthelasteditwins",
                () -> EditViewGameTests::ofTwoPlayersTheLastEditWins);
        TEST_FUNCTIONS.register(
                "anoversizeddonororgenemapfailsthedecode",
                () -> EditViewGameTests::anOversizedDonorOrGeneMapFailsTheDecode);
        TEST_FUNCTIONS.register(
                "thegenelistfitsitsbound", () -> EditViewGameTests::theGeneListFitsItsBound);
        TEST_FUNCTIONS.register(
                "apickwithin34issavednudged",
                () -> ApplyColourGameTests::aPickWithin34IsSavedNudged);
        TEST_FUNCTIONS.register(
                "afollowereditedaloneisrefused",
                () -> ApplyColourGameTests::aFollowerEditedAloneIsRefused);
        TEST_FUNCTIONS.register(
                "anudgedswatchthenanothereditthenthedonorleaves",
                () -> ApplyColourGameTests::aNudgedSwatchThenAnotherEditThenTheDonorLeaves);
        TEST_FUNCTIONS.register(
                "asavedpresetisresolved", () -> ApplyColourGameTests::aSavedPresetIsResolved);
        TEST_FUNCTIONS.register(
                "apresetusedagainisnudgedatapply",
                () -> ApplyColourGameTests::aPresetUsedAgainIsNudgedAtApply);
        TEST_FUNCTIONS.register(
                "aneditstorestheoldcolourashidden",
                () -> ApplyColourGameTests::anEditStoresTheOldColourAsHidden);
        TEST_FUNCTIONS.register(
                "hiddencoloursreachtheanimalandnotracker",
                () -> ApplyColourGameTests::hiddenColoursReachTheAnimalAndNoTracker);
        TEST_FUNCTIONS.register(
                "asyringehidesthecoloursofitsowngenome",
                () -> ApplyColourGameTests::aSyringeHidesTheColoursOfItsOwnGenome);
        TEST_FUNCTIONS.register(
                "noblockupdatetagholdsahiddencolour",
                () -> ApplyColourGameTests::noBlockUpdateTagHoldsAHiddenColour);
        TEST_FUNCTIONS.register(
                "twoeggswithunequalhiddencoloursdonotstack",
                () -> ApplyColourGameTests::twoEggsWithUnequalHiddenColoursDoNotStack);
        TEST_FUNCTIONS.register(
                "ananimalsavedwithouthiddencoloursloadswithnone",
                () -> ApplyColourGameTests::anAnimalSavedWithoutHiddenColoursLoadsWithNone);
        // The named variants and the variant of the biome on the server (F1.5b Task 24).
        TEST_FUNCTIONS.register(
                "athreegenevariantapplieswithnofreeeditslot",
                () -> NamedVariantGameTests::aThreeGeneVariantAppliesWithNoFreeEditSlot);
        TEST_FUNCTIONS.register(
                "agenethatisnotisolatedisrefused",
                () -> NamedVariantGameTests::aGeneThatIsNotIsolatedIsRefused);
        TEST_FUNCTIONS.register(
                "adriveat99percentisrefused",
                () -> NamedVariantGameTests::aDriveAt99PercentIsRefused);
        TEST_FUNCTIONS.register(
                "anamedvariantwishofanoldversionisrefused",
                () -> NamedVariantGameTests::aNamedVariantWishOfAnOldVersionIsRefused);
        TEST_FUNCTIONS.register(
                "aforgededitofalockedgeneisrefused",
                () -> NamedVariantGameTests::aForgedEditOfALockedGeneIsRefused);
        TEST_FUNCTIONS.register(
                "askinthatthespecieslacksisrefused",
                () -> NamedVariantGameTests::aSkinThatTheSpeciesLacksIsRefused);
        TEST_FUNCTIONS.register(
                "apickwithahealtheditinonewishpasses",
                () -> NamedVariantGameTests::aPickWithAHealthEditInOneWishPasses);
        TEST_FUNCTIONS.register(
                "athousandhatchesneverpickanamedvariant",
                () -> NamedVariantGameTests::aThousandHatchesNeverPickANamedVariant);
        TEST_FUNCTIONS.register(
                "ayoungdoesnotinheritthename",
                () -> NamedVariantGameTests::aYoungDoesNotInheritTheName);
        TEST_FUNCTIONS.register(
                "anamedvariantgeneshowsontheeggandtheanimal",
                () -> NamedVariantGameTests::aNamedVariantGeneShowsOnTheEggAndTheAnimal);
        TEST_FUNCTIONS.register(
                "therowthepreviewandthetubehaveonevariant",
                () -> NamedVariantGameTests::theRowThePreviewAndTheTubeHaveOneVariant);
        TEST_FUNCTIONS.register(
                "adriveswapdropsthepickatsynthesis",
                () -> NamedVariantGameTests::aDriveSwapDropsThePickAtSynthesis);
        TEST_FUNCTIONS.register(
                "anuntouchedsequencerprintsthebiomevariant",
                () -> NamedVariantGameTests::anUntouchedSequencerPrintsTheBiomeVariant);
        TEST_FUNCTIONS.register(
                "arefusedbegintakesnobase", () -> NamedVariantGameTests::aRefusedBeginTakesNoBase);
        // The edits belong to the drive that they were made on.
        TEST_FUNCTIONS.register(
                "theeditsstaywiththeirdriveatbegin",
                () -> NamedVariantGameTests::theEditsStayWithTheirDriveAtBegin);
        TEST_FUNCTIONS.register(
                "adrivewithoutthebaseprintsitsowndinosaur",
                () -> NamedVariantGameTests::aDriveWithoutTheBasePrintsItsOwnDinosaur);
        TEST_FUNCTIONS.register(
                "arollonanotherdriveisforacleananimal",
                () -> ColourButtonGameTests::aRollOnAnotherDriveIsForACleanAnimal);
        TEST_FUNCTIONS.register(
                "apresetonanotherdriveisunderitsowndinosaur",
                () -> ColourButtonGameTests::aPresetOnAnotherDriveIsUnderItsOwnDinosaur);
        TEST_FUNCTIONS.register(
                "arollisforthedinosaurthatthepageshows",
                () -> ColourButtonGameTests::aRollIsForTheDinosaurThatThePageShows);
        TEST_FUNCTIONS.register(
                "apresetisunderthedinosaurthatthepageshows",
                () -> ColourButtonGameTests::aPresetIsUnderTheDinosaurThatThePageShows);
        TEST_FUNCTIONS.register(
                "onitsowndrivethestoreddinosaurdecides",
                () -> ColourButtonGameTests::onItsOwnDriveTheStoredDinosaurDecides);
        // The skin set of the fossil biome (F2.4).
        TEST_FUNCTIONS.register(
                "avelociraptorfromdesertfossilsisnublarandonefrombadlandsfossilsissorna",
                () ->
                        NamedVariantGameTests
                                ::aVelociraptorFromDesertFossilsIsNublarAndOneFromBadlandsFossilsIsSorna);
        TEST_FUNCTIONS.register(
                "agallimimusmostlyfrombadlandsshowsthesecondsetandwithequaldnathebaseset",
                () ->
                        NamedVariantGameTests
                                ::aGallimimusMostlyFromBadlandsShowsTheSecondSetAndWithEqualDnaTheBaseSet);
        TEST_FUNCTIONS.register(
                "overtwentymalesornacloneseachistheplainsornasetwithnolayerpicks",
                () ->
                        NamedVariantGameTests
                                ::overTwentyMaleSornaClonesEachIsThePlainSornaSetWithNoLayerPicks);
        TEST_FUNCTIONS.register(
                "adriveat99percentdropsthekeptpickandstoresthehealthedit",
                () ->
                        NamedVariantGameTests
                                ::aDriveAt99PercentDropsTheKeptPickAndStoresTheHealthEdit);
        // The named-variant log line and the debug preset command (F1.5b Task 26).
        TEST_FUNCTIONS.register(
                "arangechangelogsthecutgenesonetime",
                () -> PresetCommandGameTests::aRangeChangeLogsTheCutGenesOneTime);
        TEST_FUNCTIONS.register(
                "debugpresetchangesnothingandneedslevel2",
                () -> PresetCommandGameTests::debugPresetChangesNothingAndNeedsLevel2);
        var gates =
                new PacketGateGameTests(
                        NublarPayloads.SERVERBOUND.stream()
                                .collect(
                                        Collectors.toUnmodifiableMap(
                                                entry -> entry.type(), entry -> entry.handler())),
                        GeneTestInit::insertGateDrive,
                        (pos, version) ->
                                new UpdateEditInfoPacket(
                                        EditCheckGameTests.rexWish(), pos, version, 1),
                        (id, version) ->
                                new SaveColourPresetPacket(
                                        id,
                                        EntityInit.TYRANNOSAURUS_REX.get(),
                                        Map.of(
                                                VariantLayer.ownSet("base"),
                                                LayerColour.of(0x3A5F2B)),
                                        version,
                                        1),
                        (id, dinosaur) ->
                                new ColourButtonPayload(
                                        id, ColourButton.NATURAL, dinosaur, Gender.FEMALE));
        TEST_FUNCTIONS.register(
                "everyclientpackethasanentry", () -> gates::everyClientPacketHasAnEntry);
        TEST_FUNCTIONS.register(
                "onlyanopensequenceracceptsanedit", () -> gates::onlyAnOpenSequencerAcceptsAnEdit);
        TEST_FUNCTIONS.register(
                "onlyanopensequencersavesapreset", () -> gates::onlyAnOpenSequencerSavesAPreset);
        TEST_FUNCTIONS.register(
                "onlyanopensequencertakesabase", () -> gates::onlyAnOpenSequencerTakesABase);
        TEST_FUNCTIONS.register(
                "onlyanopensequenceranswersacolourbutton",
                () -> gates::onlyAnOpenSequencerAnswersAColourButton);
        TEST_FUNCTIONS.register(
                "onlyanopenincubatortakesanegg", () -> gates::onlyAnOpenIncubatorTakesAnEgg);
        TEST_FUNCTIONS.register(
                "onlyanopenincubatormovesanegg", () -> gates::onlyAnOpenIncubatorMovesAnEgg);
        TEST_FUNCTIONS.register(
                "onlyavalidmenucanswitchmachines", () -> gates::onlyAValidMenuCanSwitchMachines);
    }

    private GeneTestInit() {
        throw new AssertionError("No instances");
    }

    /** Puts a drive that takes every colour preset into the Sequencer, for the packet tests. */
    private static void insertGateDrive(SequencerBlockEntity machine) {
        var fish = EditCheckGameTests.fullSample(EntityTypes.TROPICAL_FISH);
        fish.setAllVariants(
                EditRules.colourNeeds().stream().map(DyeColor::getSerializedName).toList());
        EditCheckGameTests.insertDrive(
                machine, EditCheckGameTests.rexDrive(UUID.randomUUID()).withSample(fish));
    }

    /**
     * Hands the test functions to the loader's registry; the NeoForge and Fabric entry points call
     * it once, after {@code ProjectNublar.init()}.
     */
    public static void loadClass() {
        // The debug pose command (F1.15 T5).
        TEST_FUNCTIONS.register(
                "aclipthatthemodellacksisrefused",
                () -> DebugPoseGameTests::aClipThatTheModelLacksIsRefused);
        TEST_FUNCTIONS.register(
                "withnowatchthereisnopreview",
                () -> DebugPoseGameTests::withNoWatchThereIsNoPreview);
        TEST_FUNCTIONS.register(
                "morethansixhundredticksarerefused",
                () -> DebugPoseGameTests::moreThanSixHundredTicksAreRefused);
        TEST_FUNCTIONS.register(
                "aclipwithnolengthneedstheticks",
                () -> DebugPoseGameTests::aClipWithNoLengthNeedsTheTicks);
        TEST_FUNCTIONS.register(
                "thesuggestionsaretheclipnamesofthedrawnmodel",
                () -> DebugPoseGameTests::theSuggestionsAreTheClipNamesOfTheDrawnModel);
        TEST_FUNCTIONS.register(
                "aquotednamewithaspaceisfoundandtheticksareread",
                () -> DebugPoseGameTests::aQuotedNameWithASpaceIsFoundAndTheTicksAreRead);
        TEST_FUNCTIONS.register(
                "apreviewchangesnothingontheserver",
                () -> DebugPoseGameTests::aPreviewChangesNothingOnTheServer);
        TEST_FUNCTIONS.register(
                "onlytheoperatorgetsthepayload",
                () -> DebugPoseGameTests::onlyTheOperatorGetsThePayload);
        TEST_FUNCTIONS.register();
    }
}
