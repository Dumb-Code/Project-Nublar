package net.dumbcode.projectnublar.datagen;

import dev.architectury.registry.registries.RegistrySupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.gametest.GameTestInit;
import net.dumbcode.projectnublar.gametest.GrowthClockTestEnvironment;
import net.dumbcode.projectnublar.gametest.HerdGameTests;
import net.dumbcode.projectnublar.gametest.HerdScaleGameTests;
import net.dumbcode.projectnublar.gametest.HerdScenes;
import net.dumbcode.projectnublar.gametest.gene.GeneTestInit;
import net.dumbcode.projectnublar.gametest.machine.CommonConfigTestEnvironment;
import net.dumbcode.projectnublar.gametest.machine.CommonSwitchTestEnvironment;
import net.dumbcode.projectnublar.gametest.machine.NetworkLookupTestEnvironment;
import net.dumbcode.projectnublar.gametest.machine.ServerConfigTestEnvironment;
import net.dumbcode.projectnublar.gametest.machine.TurboTestEnvironment;
import net.dumbcode.projectnublar.gametest.power.PowerTestInit;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestEnvironments;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.gamerules.GameRuleMap;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Generates the vanilla GameTest data of the mod: one test instance per test function of
 * {@link GameTestInit}, {@link GeneTestInit} and {@link PowerTestInit}
 * ({@code data/projectnublar/test_instance/<id>.json}) and the mod's test environments
 * ({@code data/projectnublar/test_environment/<name>.json}).
 *
 * <p>26.2 runs all tests of one environment at the same time, as one batch, with their templates
 * 5 blocks apart. A herd reaches about 31 blocks for new members, so herds of neighbouring arenas
 * would merge. Each herd test therefore has its own empty environment, named after the test, and
 * runs alone, as every test did on 1.20.1. A test's animals stay in the world after it ends, so
 * on the GameTest server each herd test first removes the dinosaurs near its arena
 * ({@code HerdGameTests}). The fossil tests and most machine tests share {@code minecraft:default}.
 * Five machine tests have an environment of their own, named after the test: the two that turn
 * the static turbo on ({@link #TURBO_ENVIRONMENTS}), the two that set the static network lookup
 * ({@link #NETWORK_LOOKUP_ENVIRONMENTS}) and {@code areloadwakesanidlemachineonce}, whose reload
 * empties the lookup caches of every machine. The scale test has {@link #SCALE_SWITCH}, because
 * it changes a config switch that other tests read.
 * The forty-eight species tests (two in the forest template, for a jump's headroom) each have an
 * environment of their own too: four replace the static species records that every dinosaur
 * reads, one empties the static gene table, one sets a risk number of the server file, one
 * replaces the static fossil table, and the other forty-one check the loaded ones.
 * Two power network tests have one too, because they count the rebuild passes of the level's
 * one manager, and so does {@code overloadtripsoffsharesthesupply}, which sets a config switch
 * that every network reads. The seven tests that move or watch the world's day time have one each
 * too ({@link #CLOCK_ENVIRONMENTS}). The growth and knockback tests share {@link #GROWTH}, except
 * those that replace the species records or need a value of the server file
 * ({@link #SERVER_CONFIG_ENVIRONMENTS}). A test whose herd is larger than its species file allows
 * swaps the species record, and its environment puts the record back
 * ({@link #SPECIES_RECORD_ENVIRONMENTS}, {@link #SCALE_SCENE_ENVIRONMENTS}).
 *
 * <p>The time limits are the 1.20.1 {@code timeoutTicks} values; the tests added on 26.2 explain
 * theirs in their Javadoc. The codec leaves out fields at their default ({@code setup_ticks} 0,
 * {@code required} true), so the files show only the other values.
 *
 * <p>Six herd tests are optional ({@code required} false): they run and report, but a failure
 * does not fail the GameTest run or {@code build}.
 * <ul>
 * <li>{@code stackedmembersseparate}: known to be flaky (handoff, ruling P14).</li>
 * <li>{@code grazingherdholdshardminimum}, {@code grazingmembersstayput},
 * {@code smallleadermoveskeepgraze}, {@code herdtravelsalongtrail} and
 * {@code herdcrossesforest}: known failures since 1.20.1, not a
 * port regression (the 1.20.1 README at commit {@code 0838bd4}: 8 or 9 of the 13 herd tests fail
 * on Forge); on 26.2 each fails in every run or in some runs (ruling P189). The herd fixes are a
 * later plan task.</li>
 * </ul>
 */
public class ModGameTestProvider extends DatapackBuiltinEntriesProvider {

    /** The empty environment of {@code scalefollowsgrowthstage}; its own batch, nothing else. */
    private static final ResourceKey<TestEnvironmentDefinition<?>> SCALE_SWITCH =
            environment("scale_switch");

    /**
     * The environments of the tests that use the static machine turbo: turbo is on for their
     * batch and off at its end, also when a test fails or times out ({@link TurboTestEnvironment}).
     */
    private static final Set<ResourceKey<TestEnvironmentDefinition<?>>> TURBO_ENVIRONMENTS =
            Set.of(environment("machinechainsmoke"),
                    environment("withturbothescreenshowsbothrunsuptotheirend"),
                    environment("ahopperchainrunstenrunswithnoplayer"),
                    environment("arunmakesonetube"),
                    environment("eachprocessorstateplaysitsownsoundevent"),
                    environment("theprocessorprocessesamber"),
                    environment("processorambertubehidesitsspecies"),
                    environment("amberwithnooriginstillgivesatube"),
                    environment("theinputslottakesamber"),
                    environment("arunaddsonebyproduct"),
                    environment("byproductsstackinthegrid"),
                    environment("astackabletubestillneedsroomforeverybyproduct"),
                    environment("azeroweightbyproductneedsnoroom"),
                    environment("eachbyproductindexproducesitsitem"),
                    environment("takinganitemoutstartstherunagain"),
                    environment("thetubekeepsthefossilsbiomegroupandsource"),
                    environment("apristineboneonanewironfiltergives35percent"),
                    environment("apristineskullgives52percent"),
                    environment("tworunsofonefossilkindgivewholepercentsthatstack"),
                    environment("twopristineneckbonesonanewironfilterstack"),
                    environment("thefiltertakesitsdurabilityfromtheconfig"),
                    environment("afilteroveritsconfigdurabilitybreaksafteronerun"),
                    environment("thelastrunofafilterbreaksit"),
                    environment("thedevfilterneverwears"),
                    environment("waternevergoesbelowzero"),
                    environment("abucketthatdoesnotfitwaits"),
                    environment("turbofinisheseachjobintwentyticks"),
                    environment("arunthatuseswaterlowersthesyncedlevel"));

    /**
     * The environments of the tests that set the static machine network lookup: the lookup set
     * when their batch starts is put back at its end, also when a test fails, times out or is
     * stopped ({@link NetworkLookupTestEnvironment}).
     */
    private static final Set<ResourceKey<TestEnvironmentDefinition<?>>>
            NETWORK_LOOKUP_ENVIRONMENTS = Set.of(environment("tabslinkmachinesofonenetwork"),
                    environment("alockedmachinetabkeepstheopenmenu"));

    /**
     * Each test that sets a common config value gets a separate batch. This includes tests
     * that need lossless copper to check exact energy transfers. The environment restores the
     * old value even on failure or timeout ({@link CommonConfigTestEnvironment}).
     */
    private static final Map<ResourceKey<TestEnvironmentDefinition<?>>,
            CommonConfigTestEnvironment> CONFIG_ENVIRONMENTS = Map.ofEntries(
                    Map.entry(environment("afullbufferneverstopsafedmachine"),
                            new CommonConfigTestEnvironment("power.unpowered_run_ticks", 0)),
                    Map.entry(environment("amachinethatdrawsnothingneverstops"),
                            new CommonConfigTestEnvironment(
                                    "power.machine_base_draw_fe_per_tick", 0)),
                    Map.entry(environment("azerogeneratorbufferstoresandoffersnothing"),
                            new CommonConfigTestEnvironment("power.basic_buffer_fe", 0)),
                    Map.entry(environment("adrivetimeofonehourreachestheclient"),
                            new CommonConfigTestEnvironment(
                                    "sequencer.drive_seconds.hard_drive", 3600)),
                    Map.entry(environment("adrawabovethebufferneedsafullbuffer"),
                            new CommonConfigTestEnvironment(
                                    "power.machine_draw.sequencer.synthesis.base", 10_000)),
                    Map.entry(environment("achangedlosskeycomputesthepathsagain"),
                            new CommonConfigTestEnvironment("power.conduit_loss.copper", 25)),
                    Map.entry(environment("aloweredlossstartsatrippednetworkagain"),
                            new CommonConfigTestEnvironment("power.conduit_loss.copper", 25)),
                    Map.entry(environment("araisedbonemealcostatthelasttickusesnothing"),
                            new CommonConfigTestEnvironment("printer.bone_meal_per_egg", 16)),
                    Map.entry(environment("araisedbonemealcostinmidprintkeepstheprogress"),
                            new CommonConfigTestEnvironment("printer.bone_meal_per_egg", 16)),
                    Map.entry(environment("anidleprinterislitbyitsownbasedraw"),
                            new CommonConfigTestEnvironment(
                                    "power.machine_draw.printer.base", 20)),
                    withoutCopperLoss("energyisneithermadenorlost"),
                    withoutCopperLoss("runningmachinesgettheirdrawbeforeanybuffercharges"),
                    withoutCopperLoss("fuelendstopsthelabafterthegeneratorbuffer"),
                    withoutCopperLoss("acreativegeneratornevertrips"),
                    withoutCopperLoss("memberskeeptheirpowerstatewhilethegeneratorchunkisunloaded"),
                    withoutCopperLoss("ageneratorwhosechunkdoesnottickcountsasaway"),
                    withoutCopperLoss("anetworkwithanawaygeneratordoesnottrip"),
                    withoutCopperLoss("runningmachinesgettheirdrawbeforeanoutsidecable"),
                    withoutCopperLoss("thehoverloadlinefollowsthenetwork"));

    private static Map.Entry<ResourceKey<TestEnvironmentDefinition<?>>, CommonConfigTestEnvironment>
            withoutCopperLoss(String id) {
        return Map.entry(environment(id),
                new CommonConfigTestEnvironment("power.conduit_loss.copper", 0));
    }

    /**
     * The environments of the overload tests that set a switch of the common config: the switch
     * is set when their batch starts and put back at its end, also when a test fails, times out
     * or is stopped ({@link CommonSwitchTestEnvironment}).
     */
    private static final Map<ResourceKey<TestEnvironmentDefinition<?>>,
            CommonSwitchTestEnvironment> CONFIG_SWITCH_ENVIRONMENTS = Map.of(
                    environment("overloadtripsoffsharesthesupply"),
                    new CommonSwitchTestEnvironment("power.overload_trips", false),
                    environment("largegeneratortripsdisabledduringridesharessupply"),
                    new CommonSwitchTestEnvironment("power.overload_trips", true));

    /**
     * The environments of the tests that move or watch the world's day time: the day time and the
     * skipped ticks of the growth clock are put back at the end of their batch, also when a test
     * fails, times out or is stopped ({@link GrowthClockTestEnvironment}). A new test that changes
     * one of the two gets a key of its own here.
     */
    private static final Set<ResourceKey<TestEnvironmentDefinition<?>>> CLOCK_ENVIRONMENTS =
            Set.of(environment("timeaddmovestheclockbyitsticksandsendsonepacket"),
                    environment("arestendsexactlyatthemaximumofthestamina"),
                    environment("acarcasshastheageandthetimeofthedeath"),
                    environment("adeadanimalkeepsitsageuntilitlivesagain"),
                    environment("ananimalthatisawayagesonlywhilegrowthison"),
                    environment("withnojumpnopacketgoesoutin200ticks"),
                    environment("abackwardtimesetaddsnothing"),
                    environment("thenetherreadstheoverworldclock"),
                    environment("anightssleepgrowsababyvelociraptor"),
                    environment("adinosaurthatdrinkseachdaylivespastdaythree"),
                    environment("ahatchlingeatsanddrinksatonceafterthehatch"),
                    environment("aspeedgeneofthirtypercentmovesthirtypercentfaster"),
                    environment("ahatchlingroarisafifthasloudasanadultroar"),
                    environment("thestatusbyteschangeonlywhenthestatuschanges"),
                    environment("arestingdinosaurisneverinvanillassleepingpose"),
                    environment("ahungryvelociraptorignoresanarmourstandandtakesthepig"),
                    environment("ahunterthatfallsbelowthepreysthreatgivesup"),
                    environment("astarvingwoundedhunterhuntson"),
                    environment("eachadulthunterrunstoitspreyatitsrunspeed"),
                    environment("atyrannosaurusofeighttenthsgrownrunsslower"),
                    environment("avelociraptorwithafastgenerunsfaster"),
                    environment("aspecieswithnorunspeedrunswiththeoldmodifier"),
                    environment("afightoftwotyrannosaurusalsorunsattherunmodifier"),
                    environment("ahunterswalktoitsfeederkeepsthemodifierofitsbehaviour"),
                    environment("thebitelandsonpreythatwalksaway"),
                    environment("avelociraptorkilledfiveticksbeforeitsbitedoesnodamage"),
                    environment("adyinganimalhasnopathandnorunningbehaviourinthenexttick"),
                    environment("ahungrytyrannosaurushuntsatriceratopsandnotavelociraptor"),
                    environment("anadulttyrannosaurusoffthelinewalkstothewateranddrinks"),
                    environment("agallimimusstaysontheedgeabovedeepwater"),
                    environment("athirstyanimalwithnowaytoitswatertriesonlynowandthen"),
                    environment("ahungryvelociraptoreatsacarcassbeforeithuntsapig"),
                    environment("avelociraptoreatsafreecarcasswhentheneareronesarefencedin"),
                    environment("astarvingtiredvelociraptoreatsfirstandliesdownafter"),
                    environment("ahuntergoesdownasixblockedge"),
                    environment("ahunterstaysonasevenblockedge"),
                    environment("ahunterrunsroundlava"),
                    environment("ahunterrunsroundfire"),
                    environment("ahunterturnsawayfromflowinglava"),
                    environment("ahunterthrownoffitswayrunsroundthecornerofafire"),
                    environment("ahunterdoesnotrunbackbeforepreyonastep"),
                    environment("ahunterclimbsawindingstairtoitsprey"),
                    environment("ananimalthatanotherholdsbackeatsinreach"),
                    environment("agallimimuseatsatafeederbehindaleaf"),
                    environment("ahungryvelociraptorhuntsacowbehindabush"),
                    environment("atyrannosaurusunderanoakbitesaplayertwoblocksaway"),
                    environment("avelociraptorreachesacowinlowleaves"),
                    environment("aherdoffourtriceratopsleavesthewaterbyanexitthreewide"),
                    environment("atriceratopsthatateattheendofalanethreewidebacksoutbeforeitturns"),
                    environment("anadultbrachiosaurusreachesafeederinaonewidealcove"),
                    environment("avelociraptordoesnoteatthroughawallorafence"),
                    environment("abrachiosaurusdoesnoteatthroughawallorafence"),
                    environment("ahunterstaysontheedgewhileitspreyrunsalongit"),
                    environment("ahuntercatchespreythatfleesataslant"),
                    environment("acalmanimalstaysonafourblockedge"),
                    environment("acalmanimalgoesdownthreeblocksunhurt"),
                    environment("atyrannosauruseatsatanopenfeederontwosides"),
                    environment("atriceratopseatsatanopenfeederontwosides"),
                    environment("abrachiosauruseatsatanopenfeederontwosides"),
                    environment("atriceratopseatsanitemafterastraightwalk"),
                    environment("younganimalsdrinkafterastraightwalk"),
                    environment("abiteshrinksthepoolbyoneshareandfeedsthebiter"),
                    environment("ahungryvelociraptorwalkstoacarcassandeats"),
                    environment("alonehatchlingeatsthecarcassinsideitshomeandnottheneareroneoutside"),
                    environment("ahungrytriceratopsignoresit"),
                    environment("astarvingtyrannosaurushuntsavelociraptor"),
                    environment("ahungrytyrannosaurusdoesnothuntatyrannosaurus"),
                    environment("atestpackcladeinneverattacksisneverhuntedalsobyastarvinghunter"),
                    environment("achasethatcannotsucceedendswhenthestaminaisempty"),
                    environment("ahunterthatgaveupstartsnohuntuntilitsrestends"),
                    environment("astarvinghuntergivesupatthesametickandhuntsagainwhenitisnolongertired"),
                    environment("astarvinganimalthatisnottiredstillgetsupatonce"),
                    environment("thefightoftwotyrannosaurusdoesnotendatanemptybar"),
                    environment("twoadulttyrannosaurusstillfightovertheirplace"),
                    environment("atestpackcladekeepsahungrytyrannosaurusoffapigandanabsentmodentryloadswithnoerror"),
                    environment("apigintwocladetagshasnocladeandlogsonewarning"),
                    environment("apigthatentersanavoidedcladeduringahuntisdroppedwithin20ticks"),
                    environment("ahungrytyrannosaurusstillhuntsacowandasurvivalplayer"),
                    environment("afeederwithonlywheatdoesnotstopahunt"),
                    environment("afeederwithmeatstillstopsahunt"),
                    environment("ababyfollowsitsparentandstopsthreeblocksaway"),
                    environment("ahatchlingdoesnotloseaparentthatwalksfaster"),
                    environment("ahungrycalfleavesitsstandingparentforafeeder"),
                    environment("ahungrycalfleavesitsstandingparentforacarcass"),
                    environment("acalfintheherdofitsparentdoesnotfollowbyitself"),
                    environment("acalfwithnowaytoitsparenttriesonlynowandthen"),
                    environment("ababystopsfollowingbeyondsixteenblocks"),
                    environment("ababydoesnotfollowaparenttenblocksabove"),
                    environment("abrachiosauruscalfstopsbesideitsparent"),
                    environment("thesamewithscalemodeoff"),
                    environment("acalfbelowitsparentonastairstopsbesideit"),
                    environment("acalfdoesnotwalkintoaparentthatwentupsixblocks"),
                    environment("twocalvesofoneparentpart"),
                    environment("ahungryherbivoredoesnotroamonahunt"),
                    environment("ahatchlinggetshungryasfastasanadult"),
                    environment("ahungryyoungcarnivorebesideapigdoesnotattackitandeatsfromameatfeeder"),
                    environment("ahungryyoungcarnivoreeatsfromacarcass"),
                    environment("alabhatchlingwithnoadultstayswithineightblocksofitshatchpoint"),
                    environment("alabhatchlingeatsinsideitshomewhenanearerfeederisoutside"),
                    environment("alabhatchlingdrinksinsideitshomewhennearerwaterisoutside"),
                    environment("aroutethatleavestheeightblocksstopsattheedge"),
                    environment("alabhatchlingbesideaherdofyoungjoinsnogroupanddoesnotfollowit"),
                    environment("alabhatchlingcountsasalonefromitsfirsttickandafteraload"),
                    environment("alabhatchlingwithanadultofitsspeciesnearwalkstothefeeder"),
                    environment("alabhatchlingpasttheyoungbandisfreeandnotalone"),
                    environment("alabhatchlingpushedtwelveblocksoutwalksbackinside"),
                    environment("alabhatchlingbehindawallwalksroundittoitshome"),
                    environment("athirstylabhatchlingbehindawallwalksroundittothewater"),
                    environment("thefirstpassofalabhatchlingkeepsitsadult"),
                    environment("ayoungoffortypercenthasnoslotandfollowsanadultoftheherd"),
                    environment("itdoesnotcountforthecapacity"),
                    environment("whenitgrowspasthalfitjoinstheherdofitsadult"),
                    environment("ababybelowaquarterstillfollowsitsparentasbefore"),
                    environment("ayoungchangestoitsparentwhenthatisinreach"),
                    environment("alabhatchlingfollowsthenearestadultofitsspecies"),
                    environment("ayoungtakesnoadultbehindawallorfiveblocksabove"),
                    environment("ayoungtwentyblocksbehindisstillayoungoftheherd"),
                    environment("ayoungleavesitsherdwithitsadult"),
                    environment("amemberthatfallstohalfleavestheherdandfollowsanadult"),
                    environment("agrazingbrachiosauruswalksatitsfloororstands"),
                    environment("apathwalkofaslowanimalgetsitsfloor"),
                    environment("aslowwaitingleadermovesatitsfloor"),
                    environment("aslowfolloweronafallbackpathmovesatitsfloor"),
                    environment("aherdofthreetriceratopskeepsitsformationonajourneyof40blocks"),
                    environment("ahungryvelociraptorhuntsapig"),
                    environment("ahungrydilophosaurushuntsapig"),
                    environment("ahungryherbivorenexttoapiggetsnoattacktarget"),
                    environment("ayoungofeachspecieshitbyasurvivalplayernevertargetstheplayer"),
                    environment("ahungryyoungcarnivorenexttoaplayergetsnoattacktarget"),
                    environment("aplayerinfulldiamondarmourwithadiamondswordishuntedbyastarvingone"),
                    environment("ahungryvelociraptorhuntsacow"),
                    environment("ahungryvelociraptorhuntsasheep"),
                    environment("ahungryvelociraptorhuntsarabbit"),
                    environment("ahungryvelociraptorhuntsavillager"),
                    environment("ahungrydilophosaurushuntsachicken"),
                    environment("ahungrydilophosaurushuntsagoat"),
                    environment("ahungrydilophosaurushuntsavillager"),
                    environment("ahungrytyrannosaurushuntsahorse"),
                    environment("ahungryvelociraptornexttoazombieasnowgolemandanarmourstandgetsnoattacktarget"),
                    environment("ahungryadultvelociraptordoesnothuntavelociraptoralsowhenitstarves"),
                    environment("astarvingtyrannosaurushuntsanothertyrannosaurusandnotitsfamily"),
                    environment("ahungrysummonedtyrannosaurushuntsasummonedtriceratops"),
                    environment("ahungryhatchedvelociraptordoesnothuntasummonedvelociraptor"),
                    environment("abitelandsonatargetthatmovesawayatsprintspeed"),
                    environment("avelociraptorcatchesarunnerwithaleadofsixblocks"),
                    environment("astartedbitelandsonatargethalfablockbeyonditsreach"),
                    environment("astartedbitemissesatargettwoblocksbeyonditsreach"),
                    environment("abitestilltakestwentyticks"),
                    environment("ahunterjudgeseachscanonce"),
                    environment("avelociraptorkeepsatarget1blockinsideitsrangeanddropsit1blockoutside"),
                    environment("avelociraptordropsatargetthatdies"),
                    environment("avelociraptordropsatargetthatleavestheworld"),
                    environment("avelociraptordropsaplayerwhogoestocreative"),
                    environment("preythatrunsoutoftherangeisletgo"),
                    environment("therangeholdsforafighttoo"),
                    environment("ahungryvelociraptorleavesacreativeplayeralone"),
                    environment("ahuntstartsat34blocksandnotat36"),
                    environment("ahungryvelociraptorwithmeatinreachofitsbodystartsnohunt"),
                    environment("aspeciesrulethatallowseverythingkeepsnolosttarget"),
                    environment("athirstyanimalinwaterdrinkswhereitstands"),
                    environment("anadulttyrannosaurusswimstoaplayerinastillboat"),
                    environment("onehundredidleanimalsrebuildnopricesin1200ticksandatmostonehundredafterareload"),
                    environment("ahungryanimalretriesonceandreachesthespotbesideitsfeeder"),
                    environment("athirstyanimalretriesonthewaytoitswater"),
                    environment("ahunterretriesonthewaytoitsprey"),
                    environment("awanderwalkandaherdwalkdonotretry"),
                    environment("ahuntertargetspreyintheshallowsandnotpreyunderwater"),
                    environment("acalfthatfollowsitsparentpaysthewaterpriceandthetoll"),
                    environment("afollowrunleavesthewaterpriceofacalfasitis"),
                    environment("noswimmerpassesalowsecurityfenceatthebank"),
                    environment("noswimmerpassesahighsecurityfenceatthebank"),
                    environment("bothswimmersleavethroughagapinthefenceatthebank"),
                    environment("anadulttyrannosaurusinathreedeeppondclimbsoutwithin600ticks"),
                    environment("anadulttyrannosaurusinafourdeeppondclimbsoutwithalongrise"),
                    environment("ahunterclimbsoutafterpreyonthebank"),
                    environment("aherdmateontheledgedoesnotkeepaswimmerinthewater"),
                    environment("fourtriceratopsclimboutatonelowplace"),
                    environment("aswimmergetsnostaminabackanddoesnotstarttorest"),
                    environment("ananimalthatrestswhenthewaterrisesstopsitsrestanddrains"),
                    environment("atiredthirstyswimmergoestothebankbeforeitswater"),
                    environment("atiredgallimimusswimstothenearestbanktenblocksawaynottothefarone"),
                    environment("atiredswimmergetstoabanktwentyfiveblocksaway"),
                    environment("itclimbsoutanddoesnotswimagainuntiltwothirds"),
                    environment("abanksearchendsinthetickinwhichafightstarts"),
                    environment("afterafailedsearchathirstyswimmermaywalktoitswater"),
                    environment("thebanksearchendsonarrival"),
                    environment("inalakewithnobankitkeepsitsgoalandsearchesonceper200ticks"),
                    environment("twentytiredswimmerswiththesameidphasestartatmosttwosearchesinonetick"),
                    environment("onanunevenbankatiredswimmergetsoutattheonlylowplace"),
                    environment("fourtiredswimmersgetoutatthesameexit"),
                    environment("atiredswimmergoestotheopenbanknottotheonebehindanelectricfence"),
                    environment("atiredswimmergoesonwiththewayofitsclimbout"),
                    environment("atiredcalfgoestothebanknottoitsparent"),
                    environment("avelociraptorinachaseswimsoneandahalftimesasfastasacalmone"),
                    environment("atyrannosaurusinachaseswimsoneandahalftimesasfastasacalmone"),
                    environment("adilophosaurusinachaseswimsoneandahalftimesasfastasacalmone"),
                    environment("ahungryhunterwithnopreygoestothebankwhenitsstaminaisempty"),
                    environment("astarvinganimalthatistiredfromaswimrestsandthengoestoitsfood"),
                    environment("ahungryanimalwithhalfitsstaminarestsonuntilitmayswim"),
                    environment("afollowerthatistiredfromaswimrestswhileitsherdtravels"),
                    environment("aherdleaderkeepswatchonlandandnotwhileitfloats"),
                    environment("anadultvelociraptorreachesfoodonatwoblockledgewithnoramp"),
                    environment("anadultvelociraptorandanadultgallimimusjumpanoakfencetoreachfood"),
                    environment("agallimimusbesideaoneblockmoundstaysinapoweredlowsecuritypaddockforsixthousandticks"),
                    environment("agallimimusjumpsoutfromthemoundwiththepoweroff"),
                    environment("onlevelgrounditmakesnojumpatalowsecurityfence"),
                    environment("aherdofgallimimusgoesoveranoakfence"),
                    environment("aherdofvelociraptorsgoesoveranoakfence"),
                    environment("atriceratopsleavingafeederinafourwidepenbacksuntilitisclearthenwalksoff"),
                    environment("withawallbehindititdoesnotback"),
                    environment("atriceratopsleavingitswaterbackstoo"),
                    environment("ananimalthatleavesfoodonthegrounddoesnotgobacktoit"),
                    environment("ananimalthatcannotbackwalksofffromfoodontheground"),
                    environment("awadinganimaldoesnotbackfromthewateratitsfeet"),
                    environment("ananimaldoesnotbackbetweentwobitesofastack"),
                    environment("ahungryanimaldoesnotbackbetweentwoitems"),
                    environment("ahungryanimaldoesnotstaywhereitsfoodwas"),
                    environment("ananimaldoesnotbackbetweentwoslotsofafeeder"),
                    environment("aherdatonefeederbacksintonobody"),
                    environment("intheopenitbacksuntilitsfrontistwoblocksfromthefeeder"),
                    environment("areversewithnootherendtakessixtyticks"),
                    environment("aturnedbodybacksinitsownlineanddoesnotturn"),
                    environment("areverseoneblockfromarimendswitheveryfootprintcolumnonground"),
                    environment("itbacksdownaoneblockstepandstandsbelow"),
                    environment("astairupbehinditstopsthereverse"),
                    environment("afencebehinditstopsthereverse"),
                    environment("anelectricfencebehinditstopsthereverse"),
                    environment("firebehinditstopsthereverse"),
                    environment("deepwaterbehindgivesnoreverse"),
                    environment("awalkthatbeginsinthereversegoesonafterit"),
                    environment("agallimimuswithitsthreatbehindneverbacks"),
                    environment("athreatthatappearsbehindstopsthereversewithinonetick"),
                    environment("acalfbehinditstopsthereverse"),
                    environment("abodyattherearflankstopsaslantedreverse"),
                    environment("aboatbehinditstopsthereverse"),
                    environment("aneighbouroneachsidedoesnotstopthereverse"),
                    environment("nosecondreversewithin100ticks"),
                    environment("theflagiswrittentwiceperreverse"),
                    environment("thereverseendswhentheanimaldies"),
                    environment("alonelabhatchlingdoesnotbackoutofitshome"),
                    environment("agallimimusherdkeepsitsdistancesofbeforethemovementbox"));

    /**
     * The environment of the test that needs the difficulty Peaceful. Vanilla sets the difficulty
     * when its batch starts and puts it back at its end; the clock goes back too, as in the
     * {@link #CLOCK_ENVIRONMENTS}.
     */
    private static final ResourceKey<TestEnvironmentDefinition<?>> PEACEFUL =
            environment("onpeacefulahuntergoesafteraplayerasonnormal");

    /** The shared environment of the growth and knockback tests that change no shared state. */
    private static final ResourceKey<TestEnvironmentDefinition<?>> GROWTH = environment("growth");

    /**
     * The environments of the tests that need the game rule {@code mob_griefing} off. Vanilla sets
     * the rule when their batch starts and puts it back at its end.
     */
    private static final Set<ResourceKey<TestEnvironmentDefinition<?>>> NO_GRIEFING_ENVIRONMENTS =
            Set.of(
                    environment("withmobgriefingoffeverylilypadstays"),
                    environment("withmobgriefingoffabreakerstillpassesleaves"),
                    environment("withmobgriefingoffthepathgoesoverthelilypads"),
                    environment("withmobgriefingoffnothingbreaksandalogstayssolid"));

    /** The environment of the tests that only need {@code growth.enabled} off. */
    private static final ResourceKey<TestEnvironmentDefinition<?>> GROWTH_OFF =
            environment("growth_off");

    /** The path searches of all dinosaurs of one level in one tick, in the server config. */
    private static final String PATH_BUDGET_KEY = "ai.path_budget_per_tick";

    /**
     * The environments of the tests that need a value of the server config: the value is set when
     * their batch starts and put back at its end, also when a test fails, times out or is stopped
     * ({@link ServerConfigTestEnvironment}).
     */
    private static final Map<ResourceKey<TestEnvironmentDefinition<?>>,
            ServerConfigTestEnvironment> SERVER_CONFIG_ENVIRONMENTS = Map.ofEntries(
                    Map.entry(GROWTH_OFF,
                            new ServerConfigTestEnvironment("growth.enabled", "false")),
                    Map.entry(environment("growsonfromitwhengrowthgoesonagain"),
                            new ServerConfigTestEnvironment("growth.enabled", "false")),
                    Map.entry(environment("afrozenanimalkeepsitsfractionwhenitsgrowthtimedoubles"),
                            new ServerConfigTestEnvironment("growth.enabled", "false")),
                    Map.entry(environment("withaminimumgrowthofzeroanewborncarcassleavesbones"),
                            new ServerConfigTestEnvironment("body.remains_min_growth", "0")),
                    Map.entry(environment("aswimmerbrakesinfourticksalsowhentheconfiggoestoonepointzero"),
                            new ServerConfigTestEnvironment("water.swim_sprint_factor", "1.5")),
                    Map.entry(environment("withashareofzeropointtwofiveacalmswimmerlosesaquarterin1200ticks"),
                            new ServerConfigTestEnvironment("water.calm_swim_drain_share", "0.25")),
                    Map.entry(environment("withasprintfactorofonepointzerothefactorstaysandthedrainisthesprintdrain"),
                            new ServerConfigTestEnvironment("water.swim_sprint_factor", "1.0")),
                    Map.entry(environment("abankinachunkthatdoesnottickisnotfoundandnochunkloads"),
                            new ServerConfigTestEnvironment("water.bank_search_radius", "64")),
                    Map.entry(environment("maxblockszeroturnsitoff"),
                            new ServerConfigTestEnvironment("movement.reverse.max_blocks", "0")),
                    Map.entry(environment("alongjumpgapintheconfigholdsthenextjump"),
                            new ServerConfigTestEnvironment("movement.jump_gap_ticks", "60")),
                    Map.entry(environment("inanenvironmentwiththevaluefourthebudgetreadsfour"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("tenloneanimalsthatallwantapathinoneticksearchfourpertickandallwalkwithinfiveticks"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("arefusedneedwalkkeepsitsgoalandwritesnocannotreachtime"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("fiveanimalsthateachaskfortwowaysineachtickallgetapath"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("ananimalonaleadkeepsitspathwhileitsnextsearchisrefused"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("ahunterneartheendofitspathkeepsthatpathwhileitsnextsearchisrefused"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("arefusedsecondtrynearwaterrunsinalatertick"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("ahunterononeroutewhosesecondtryforanewgoalisrefusednevergetstheoldrouteasthepathtothenewgoal"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("arefusedledgesearchmarksnoledgefailedandgoesoninthenexttick"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("aswimmerwhoseclimboutsearchisrefusedasksagaininthenexttick"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("arefusedbanksearchclosesnobank"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")),
                    Map.entry(environment("arefusedplanafterablockchangekeepsthepathandrunsinthenexttick"),
                            new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4")));

    /**
     * The environments of the tests that swap a species record with {@code HerdScenes.swapCapacity},
     * for a herd that is larger than the shipped file allows: the records that were loaded when their
     * batch started are put back at its end, also when a test fails, times out or is stopped
     * ({@link HerdScenes.SpeciesRecordsEnvironment}). Such a test fails at once when its key is
     * missing here.
     */
    private static final Set<ResourceKey<TestEnvironmentDefinition<?>>>
            SPECIES_RECORD_ENVIRONMENTS = Set.of(
                    environment("twentygallimimusformoneherdoftwenty"),
                    environment("twentyformoneherdbesidealeftoverherd"),
                    environment("grazingherdholdshardminimum"),
                    environment("grazingmembersstayput"),
                    environment("smallleadermoveskeepgraze"),
                    environment("herdtravelsalongtrail"),
                    environment("herdcrossesforest"),
                    environment("herdpassescorridor"),
                    environment("aspecieswiththesolidmodeisstoppedbyleaves"),
                    environment("aherdsizeeditchangesthegroupcapacity"),
                    environment("aherdsceneoffiftyisoneherdoffifty"));

    /**
     * The environments of the scale scenes ({@code HerdScaleGameTests}). Each has three parts, all put
     * back at the end of the batch: the species records, the path budget of a normal world (4) in
     * place of the 1,000 of the GameTest server, and the day time.
     */
    private static final Set<ResourceKey<TestEnvironmentDefinition<?>>> SCALE_SCENE_ENVIRONMENTS =
            Set.of(
                    environment("aherdoftwelvewalksthestrip"),
                    environment("aherdoftwentywalksthestrip"));

    private static final int SETUP_TICKS = 0;
    /**
     * The time limit of each species test: its steps end within 10 ticks, those of
     * {@code dinosauraliveatdawngetseveryneedtick} within about 30 and those of
     * {@code eatstopswithoutadiet} and {@code eatleavesfoodoutsideitsdiet} within 82; the limit
     * is the scale test's 100.
     */
    private static final int SPECIES_TEST_TICKS = 100;

    private static final List<TestEntry> TESTS = List.of(
            herdTest("fivegallimimusformoneherdledbythestrongest", HerdGameTests.ARENA, 600),
            herdTest("twentygallimimusformoneherdoftwenty", HerdGameTests.ARENA, 1200),
            herdTest("strongernewcomerleadsatonce", HerdGameTests.ARENA, 600),
            herdTest("deadmemberleavesitsherd", HerdGameTests.ARENA, 400),
            herdTest("deadmemberleavesitsherdbesidealeftoverherd", HerdGameTests.ARENA, 400),
            herdTest("twentyformoneherdbesidealeftoverherd", HerdGameTests.ARENA, 1200),
            optionalHerdTest("grazingherdholdshardminimum", HerdGameTests.TRACK, 3000),
            optionalHerdTest("grazingmembersstayput", HerdGameTests.TRACK, 3400),
            optionalHerdTest("smallleadermoveskeepgraze", HerdGameTests.TRACK, 2400),
            optionalHerdTest("stackedmembersseparate", HerdGameTests.ARENA, 600),
            optionalHerdTest("herdtravelsalongtrail", HerdGameTests.TRACK, 3200),
            optionalHerdTest("herdcrossesforest", HerdGameTests.FOREST, 4000),
            herdTest("herdpassescorridor", HerdGameTests.CORRIDOR, 4000),
            new TestEntry("scalefollowsgrowthstage", HerdGameTests.ARENA, 100, SCALE_SWITCH, true),
            // Under an open sky: the adult Brachiosaurus is higher than vanilla's barrier roof.
            new TestEntry("summoneddinosaurtakesspeciesstats", HerdGameTests.ARENA, SPECIES_TEST_TICKS,
                    environment("summoneddinosaurtakesspeciesstats"), true, true),
            speciesTest("specieschangereachesalivinganimal"),
            speciesTest("aspecieswithnorecordusesthefallback"),
            speciesTest("spawneggdinosaurstartsatfullhealth"),
            speciesTest("loadeddinosaurkeepsitssavedhealth"),
            speciesTest("summoneddinosaurlivespastdawn"),
            speciesTest("summoneddinosaurlivespastdawnafteralateclock"),
            speciesTest("killedbeforeitsfirsttickstaysdead"),
            speciesTest("eatstopswithoutadiet"),
            speciesTest("eatleavesfoodoutsideitsdiet"),
            speciesTest("daycountsurvivessaveandload"),
            speciesTest("starveddinosaurstaysdeadaftersaveandload"),
            speciesTest("needtimesandcountssurvivesaveandload"),
            fossilTest("everybiomegroupholdsabiome", 20),
            fossilTest("vanillabiomesresolvetothespecgroups", 20),
            fossilTest("amberoredropsamberwithitsorigin", 20),
            fossilTest("ambertooltiphidesthespecies", 20),
            fossilTest("everyspecieshasablockforitspiecesonly", 20),
            fossilTest("silktouchdropstheorewithitsstate", 20),
            fossilTest("aminedoregivesitsfossil", 20),
            fossilTest("afossiltubeshowsspeciespercentandstate", 20),
            fossilTest("anambertubehidesitsspecies", 20),
            fossilTest("fossildropsfollowtoolandquality", 20),
            fossilTest("aspecialpieceyieldsoneandahalftimes", 20),
            fossilTest("thefossilitemstabholdseveryfossilinfourqualities", 20),
            fossilTest("afossilnamesqualityspeciesandpiece", 20),
            fossilTest("serverpublishessixfossilspecies", 20),
            fossilTest("everyfossiloreandamberoreoccludes", 20),
            // The animal card data (F1.4 Task 11): reads the loaded cards, so the default batch.
            new TestEntry("theserverholdsacardforashippedfile", HerdGameTests.ARENA, 20,
                    GameTestEnvironments.DEFAULT_KEY, true),
            // The gene data sync (F1.4 Task 18b), registered by GeneTestInit.
            new TestEntry("thesyncnameseverygeneoftheserver", HerdGameTests.ARENA, 20,
                    GameTestEnvironments.DEFAULT_KEY, true),
            new TestEntry("asyncneverreplacesthegenesofitsownserver", HerdGameTests.ARENA, 20,
                    GameTestEnvironments.DEFAULT_KEY, true),
            fossilTest("fossiloreamountmatchesthetarget", 20),
            fossilTest("nofossiloreinanunlistedbiome", 20),
            fossilTest("aveinholdsonespecies", 20),
            fossilTest("aveintakesthegroupofitsownheight", 20),
            fossilTest("aveinthatseeksairtouchesairandkeepsitssize", 20),
            fossilTest("aveinseeksaironlyinitsownbiomegroup", 20),
            fossilTest("apiecewithoutablockstaysstone", 20),
            fossilTest("veinblocksstaynearthebasequality", 20),
            fossilTest("askeletonclusterholdsoneanimal", 20),
            fossilTest("aveinwritesonlyhoststone", 20),
            fossilTest("aveinstaysinsideitsspeciesdepthband", 20),
            fossilTest("amberorestoresdepthbandandbiomegroup", 20),
            fossilTest("thepouchrefusesotheritems", 20),
            fossilTest("fossilsoftwobiomegroupsstayapart", 20),
            fossilTest("thepouchkeepsitscontents", 20),
            fossilTest("theopenpouchcannotmove", 20),
            fossilTest("afossilclickedonthepouchgoesin", 20),
            fossilTest("amberclickedonthepouchgoesin", 20),
            fossilTest("whatdoesnotfitstaysonthecursor", 20),
            fossilTest("anotheritemstaysoutofthepouch", 20),
            fossilTest("arightclickwithafossilputsnothingin", 20),
            fossilTest("arightclicktakesonestackout", 20),
            fossilTest("arightclickonanemptypouchmovesnothing", 20),
            fossilTest("takeoutandinsertlosenothing", 20),
            fossilTest("theopenpouchtakesnoclick", 20),
            fossilTest("thepouchcollectspickedupfossils", 20),
            fossilTest("apickupdelayisrespected", 20),
            fossilTest("otheritemsgototheinventory", 20),
            fossilTest("afullpouchsendstheresttotheinventory", 20),
            fossilTest("apickupwhilethepouchscreenisopenisnotlost", 20),
            fossilTest("thepouchemptiesintotheprocessor", 20),
            fossilTest("anunmodifiableslotconsumesbothpouchclicks", 20),
            machineTest("sequencersynthstartswithgeneratoroncore", 200),
            machineTest("sequencercorereceivesenergy", 200),
            // The Sequencer on the machine framework (F1.4 Task 3).
            machineTest("asurvivalplayerbuildsitinthevideoorder", 20),
            machineTest("themonitorisrefusedbeforethecomputer", 20),
            machineTest("ahalfbuiltsequencerrefusesitemsandenergy", 40),
            machineTest("theupdatetagroundtrips", 40),
            machineTest("thecreativeitemplacesafullsequencer", 20),
            machineTest("ageneratoronanycellfillsthesequencer", 40),
            machineTest("synthesisdrawsitsenergyforreal", 40),
            machineTest("sequencingandsynthesistogetherdrawthesum", 40),
            machineTest("amenuslotaftertheinventorytakesnoshiftclick", 20),
            // The Task 3 fix round: the embryo slot, the chip times (D139), the old Sequencer's
            // cells and the hook that removes them.
            machineTest("adnatubeneverreachestheemptytubeslot", 20),
            machineTest("synthesisneverusesadnatube", 40),
            machineTest("thechipsetsthesynthesistime", 20),
            machineTest("anoldsequencerremovesitselfwithnodrop", 20),
            machineTest("thebasehookbeforethecellcheckchangesnothing", 40),
            // The synthesis run (F1.6 Task 5). Most runs use the dev chip (10 ticks); the test of
            // the large draw sets a config value (CONFIG_ENVIRONMENTS).
            machineTest("arunturnsabirdembryointoadinoembryosyringeandtakesoneuse", 60),
            machineTest("nothingleavesatankbeforethelasttick", 60),
            machineTest("theshownlevelsfallwhiletherungoeson", 60),
            machineTest("adevchiprunendsaftertenpaidticks", 60),
            machineTest("eachchiptiersetsitsruntime", 60),
            machineTest("arunplaysthesynthesisfinishedsoundonce", 60),
            machineTest("thedonecountrisesonceforeachfinishedrun", 80),
            machineTest("alatebeginnevercancelsarun", 40),
            machineTest("beginneedsthedrawofthenexttick", 40),
            configuredMachineTest("adrawabovethebufferneedsafullbuffer", 40),
            machineTest("anidlemachinelosesitsnopowerreasonwhenthebufferfills", 40),
            machineTest("cancelatfiftysevenpercenttakes285millibucketsandfourofeach", 40),
            machineTest("achipswapbeforecancelchangestheusedshare", 40),
            machineTest("afulloutputslotholdstherunandkeepstheoldresult", 60),
            machineTest("arunwithnopowerkeepsitsticksanditslevels", 80),
            machineTest("aremovedsyringeholdstherunwithnoinput", 80),
            machineTest("aswappedchipkeepstheticksandtherunstilltakesoneuse", 40),
            machineTest("aremovedtankkeepsthelevelsandthepriceoftherun", 60),
            machineTest("arunsavedandloadedendsoncewithoneuse", 60),
            machineTest("abucketemptieswhenhalfabucketfitsandwaitswhenlessfits", 40),
            machineTest("abucketthatwaitedgoesinwhenabiggertankcomes", 40),
            machineTest("atakenouttankstopstheintakeatonce", 40),
            machineTest("ahoppertakestheemptybucketandneverawaterbucket", 120),
            machineTest("astackofwaterbucketslosesnobucket", 140),
            machineTest("aboneblockcountsnineandwaitsuntilninefit", 40),
            machineTest("wheatasaplingandleavescountasplantmatter", 40),
            machineTest("eachtanktierholdsitsbucketsanditsmatter", 40),
            machineTest("eachchiptierdrawsitsfeandonlywhiletherungoeson", 80),
            machineTest("bothjobsdrawthesum", 40),
            machineTest("abrokensequencerdropseverystackwithitscomponents", 60),
            machineTest("anoldrunwithatesttubewaitsandlosesnothing", 40),
            machineTest("awaterlevelabovethenewlimitloadsandstays", 40),
            machineTest("themenusendstheusesthereasonandthedonecount", 60),
            machineTest("cancelsynthisitsownbutton", 40),
            machineTest("thesyringecarriesthegenomeofbegin", 60),
            machineTest("adrivetakenoutorswappedduringarunchangesnothing", 60),
            machineTest("anoldrunwithnogenometakestheeditdataatitsend", 60),
            machineTest("arunwithabrokengenometakesandmakesnothing", 80),
            machineTest("beginnameseachreasoninitsorder", 160),
            machineTest("beginwithareasonchangesnothing", 160),
            machineTest("agenomebelowtheclonethresholdcannotstart", 40),
            machineTest("aspeciesthatisnotonthedrivecannotstartatathresholdofzero", 40),
            machineTest("slotseventakesonlyabirdembryosyringe", 20),
            machineTest("anoldtubeintheoutputslotblocksbeginuntilitistaken", 40),
            machineTest("synthesisaloneplaysitsstartitspowerdownanditsfinishedsound", 100),
            // The Sequencer's looks (F1.4 Task 7).
            machineTest("apoweredsequencerisnotdarkandanunpoweredoneis", 80),
            // The Sequencer's sequencing run (F1.4 Task 4): an SSD run is 200 ticks, a Hard Drive
            // run 400 (D544).
            machineTest("atubeaddsitspercentandtheemptytubecomesback", 320),
            machineTest("asyringeaddsitspercentandtheemptysyringecomesback", 320),
            machineTest("asecondtubeaddsandneverresets", 560),
            machineTest("twoparrotcoloursgivetwoentries", 560),
            machineTest("adesertfossiltubechangesthebiomeshare", 320),
            machineTest("anambertubeaddstoitsspeciesandtheentrynamesit", 320),
            machineTest("aharddrivetakestwentysecondsandanssdten", 520),
            machineTest("themeterfallsonlywhileasampleruns", 40),
            machineTest("thedevssddrawslikeanssdandtakestenticks", 40),
            machineTest("withnopowerthesamplepausesandkeepsitsprogress", 480),
            machineTest("afullleftoverslotholdstherunatitsend", 320),
            machineTest("anotheritemintheleftoverslotholdstherun", 320),
            machineTest("ahopperthattakestheleftoverletstherunend", 400),
            machineTest("ahopperthatrefillstheleftoverslotneverlosesanitem", 520),
            machineTest("therunsurvivesasaveandload", 360),
            machineTest("aswappeddrivestartstherunagain", 560),
            machineTest("nodriveornosampleraisesnoinput", 40),
            machineTest("thedriveslotholdsonedrive", 80),
            machineTest("onlyatubeorsyringewithdnaisasample", 20),
            // The final fixes of F1.4; each loader's entry point registers the first one.
            machineTest("apipethatonlytestschangesnothing", 40),
            machineTest("aswapinthelastticknevergetstheotherdna", 520),
            new TestEntry("adrivetimeofonehourreachestheclient", HerdGameTests.ARENA, 40,
                    environment("adrivetimeofonehourreachestheclient"), true),
            machineTest("asamplewhoseentryisfullsaysso", 40),
            machineTest("therunthatfillsanentrysayssoforthenexttube", 320),
            machineTest("anetheritetankholdsmorethanadiamondone", 40),
            new TestEntry("withturbothescreenshowsbothrunsuptotheirend", HerdGameTests.ARENA, 40,
                    environment("withturbothescreenshowsbothrunsuptotheirend"), true),
            // The "screen open" flag on the test machine and the Sequencer's door (F1.4 Task 5).
            machineTest("anopenmenusetstheflagandasecondplayerkeepsit", 20),
            machineTest("theflagclearswhenthelastplayerleaves", 20),
            machineTest("aremovedplayerclosestheflag", 20),
            machineTest("theflagsendsonesyncperchange", 80),
            machineTest("areloadedmachinehasaclosedscreen", 40),
            machineTest("thedoorisopententicksafteraplayeropensthescreen", 40),
            machineTest("acloseinthemiddlestartsfromthecurrentangle", 20),
            machineTest("anopensequencerisanimatedandanidleclosedoneisnot", 80),
            machineTest("aflipsendsitssyncatonce", 40),
            // The Sequencer's dye colour (F1.4 Task 8).
            machineTest("adyesetsthecolourandusesonedye", 20),
            machineTest("thesamecolourusesnothing", 40),
            machineTest("acreativeplayerkeepsthedye", 20),
            machineTest("thecoloursurvivesasaveandload", 20),
            machineTest("thecolourisintheupdatetag", 40),
            machineTest("ahalfbuiltsequencertakesnodye", 20),
            machineTest("alockedsequencertakesnodye", 20),
            machineTest("anadventureplayertakesnodye", 20),
            machineTest("awetspongeclearsthesequencerscolourandstayswet", 20),
            machineTest("awetspongeonasequencerwithnocolouropensnoscreen", 20),
            machineTest("asequencersavedbeforethechangekeepsitscolour", 20),
            machineTest("thesequencerstillsavesitscolouratthesaveroot", 20),
            machineTest("anadventureplayerwithaspongechangesnothing", 20),
            // The Sequencer's sound events (F1.4 Task 10).
            machineTest("eachsequencerstateplaysitsownevent", 480),
            machineTest("aheldrunplaysthefinishedsoundonlywhenitends", 320),
            machineTest("thedoorplaysitsownopenandcloseevents", 20),
            // An environment of its own (F1.10): its first stage turns the static turbo on.
            new TestEntry("machinechainsmoke", HerdGameTests.ARENA, 600,
                    environment("machinechainsmoke"), true),
            machineTest("thepartsgooninorder", 20),
            machineTest("apartoutoforderisrefused", 20),
            new TestEntry("arunmakesonetube", HerdGameTests.ARENA, 40,
                    environment("arunmakesonetube"), true),
            new TestEntry("eachprocessorstateplaysitsownsoundevent", HerdGameTests.ARENA, 80,
                    environment("eachprocessorstateplaysitsownsoundevent"), true),
            new TestEntry("theprocessorprocessesamber", HerdGameTests.ARENA, 40,
                    environment("theprocessorprocessesamber"), true),
            new TestEntry("processorambertubehidesitsspecies", HerdGameTests.ARENA, 40,
                    environment("processorambertubehidesitsspecies"), true),
            new TestEntry("amberwithnooriginstillgivesatube", HerdGameTests.ARENA, 40,
                    environment("amberwithnooriginstillgivesatube"), true),
            speciesTest("originlessamberrollsbothspeciesandyield"),
            new TestEntry("theinputslottakesamber", HerdGameTests.ARENA, 40,
                    environment("theinputslottakesamber"), true),
            new TestEntry("thetubekeepsthefossilsbiomegroupandsource", HerdGameTests.ARENA, 40,
                    environment("thetubekeepsthefossilsbiomegroupandsource"), true),
            machineTest("thetubeslottakesonlyaplaintesttube", 20),
            new TestEntry("apristineboneonanewironfiltergives35percent",
                    HerdGameTests.ARENA, 40,
                    environment("apristineboneonanewironfiltergives35percent"), true),
            new TestEntry("apristineskullgives52percent", HerdGameTests.ARENA, 40,
                    environment("apristineskullgives52percent"), true),
            new TestEntry("tworunsofonefossilkindgivewholepercentsthatstack",
                    HerdGameTests.ARENA, 100,
                    environment("tworunsofonefossilkindgivewholepercentsthatstack"), true),
            new TestEntry("twopristineneckbonesonanewironfilterstack",
                    HerdGameTests.ARENA, 100,
                    environment("twopristineneckbonesonanewironfilterstack"), true),
            new TestEntry("thefiltertakesitsdurabilityfromtheconfig", HerdGameTests.ARENA, 40,
                    environment("thefiltertakesitsdurabilityfromtheconfig"), true),
            new TestEntry("afilteroveritsconfigdurabilitybreaksafteronerun",
                    HerdGameTests.ARENA, 40,
                    environment("afilteroveritsconfigdurabilitybreaksafteronerun"), true),
            new TestEntry("thelastrunofafilterbreaksit", HerdGameTests.ARENA, 40,
                    environment("thelastrunofafilterbreaksit"), true),
            new TestEntry("thedevfilterneverwears", HerdGameTests.ARENA, 40,
                    environment("thedevfilterneverwears"), true),
            machineTest("eachchiptiersetstheruntime", 20),
            machineTest("eachtanktiersetsthecapacity", 20),
            machineTest("thetankslottakesanetheritetank", 20),
            machineTest("anupgradeinitsslotequalsarightclick", 20),
            new TestEntry("waternevergoesbelowzero", HerdGameTests.ARENA, 40,
                    environment("waternevergoesbelowzero"), true),
            machineTest("apoweredprocessorisnotdarkandanunpoweredoneis", 80),
            machineTest("theprocessordrawspoweronlywhileitruns", 20),
            machineTest("nopowerpausestherunandkeepsitsprogress", 200),
            machineTest("nofilterraiseswrongfilter", 20),
            machineTest("amissingwaterortuberaisesnoinput", 20),
            machineTest("awaterbucketfillsthetankandcomesbackempty", 20),
            new TestEntry("abucketthatdoesnotfitwaits", HerdGameTests.ARENA, 40,
                    environment("abucketthatdoesnotfitwaits"), true),
            machineTest("themenusyncswaterandtime", 20),
            machineTest("thetankandtheprogresssurvivesaveandload", 20),
            machineTest("theprocessorupdatetagroundtrips", 20),
            machineTest("adyecoloursaprocessorandopensnoscreen", 20),
            machineTest("theprocessorkeepsitscolouranditswateracrossareload", 20),
            machineTest("aprocessorsavedbeforethedyeloadswithitswaterandnocolour", 20),
            machineTest("awetspongeclearstheprocessor", 20),
            machineTest("anunfinishedprocessortakesnodye", 20),
            machineTest("anidleprocessorstaysonitsrendererandsendsnothing", 200),
            machineTest("ageneratoronanycellfillstheprocessor", 200),
            new TestEntry("ahopperchainrunstenrunswithnoplayer", HerdGameTests.ARENA, 600,
                    environment("ahopperchainrunstenrunswithnoplayer"), true),
            machineTest("ahopperfeedsafilterandawaterbucket", 60),
            machineTest("bucketwatertransfersonlyonthenexttick", 20),
            machineTest("awaitingwaterbucketdoesnotleave", 60),
            machineTest("ahoppercannottakethefossilortheemptytube", 60),
            machineTest("ahoppercannotfeedanupgradeslot", 60),
            machineTest("waterentersthroughanycell", 20),
            machineTest("onlywaterenters", 20),
            machineTest("anunfinishedprocessortakesnothing", 60),
            machineTest("thecreativeitemplacesafullprocessor", 20),
            machineTest("themaxupgradeditemhasadiamondtankachipandfullwater", 20),
            machineTest("rigfillstheprocessor", 20),
            new TestEntry("arunaddsonebyproduct", HerdGameTests.ARENA, 40,
                    environment("arunaddsonebyproduct"), true),
            new TestEntry("byproductsstackinthegrid", HerdGameTests.ARENA, 40,
                    environment("byproductsstackinthegrid"), true),
            machineTest("afullgridstopstherun", 20),
            machineTest("noroomforabyproductstopstherun", 20),
            new TestEntry("astackabletubestillneedsroomforeverybyproduct", HerdGameTests.ARENA, 40,
                    environment("astackabletubestillneedsroomforeverybyproduct"), true),
            new TestEntry("azeroweightbyproductneedsnoroom", HerdGameTests.ARENA, 40,
                    environment("azeroweightbyproductneedsnoroom"), true),
            new TestEntry("eachbyproductindexproducesitsitem", HerdGameTests.ARENA, 40,
                    environment("eachbyproductindexproducesitsitem"), true),
            new TestEntry("takinganitemoutstartstherunagain", HerdGameTests.ARENA, 40,
                    environment("takinganitemoutstartstherunagain"), true),
            machineTest("breakinganypartdropseveryslotonceandtheparts", 20),
            machineTest("processorpipewater", 20),
            // Each loader's entry point registers this one (F1.6 Task 5).
            machineTest("sequencerpipewater", 20),
            machineTest("generatoronpartfillseachmachine", 200),
            machineTest("loadconditionfollowsfeatureswitch", 20),
            speciesTest("dinosaurdiesonceofthirstandhunger"),
            speciesTest("latedinosaurgetsnoearlierneedticks"),
            speciesTest("dinosauraliveatdawngetseveryneedtick"),
            speciesTest("severaldueneedtimesgiveonetickeach"),
            speciesTest("deaddinosaurgetsnodueneedtick"),
            speciesTest("foodsourcetagsholdtheiranimals"),
            speciesTest("thirstydinosaurstaysthirstyaftersaveandload"),
            // F1.4d A6: longer than a species test, for the full drinks of 100 ticks in each.
            herdTest("abrachiosaurusdoesnotdrinkwherewaterturnedtolava", HerdGameTests.ARENA, 500),
            herdTest("adilophosaurusdoesnotdrinkwherewaterturnedtolava", HerdGameTests.ARENA, 500),
            herdTest("agallimimusdoesnotdrinkwherewaterturnedtolava", HerdGameTests.ARENA, 500),
            herdTest("atriceratopsdoesnotdrinkwherewaterturnedtolava", HerdGameTests.ARENA, 500),
            herdTest("atyrannosaurusdoesnotdrinkwherewaterturnedtolava", HerdGameTests.ARENA, 500),
            herdTest("avelociraptordoesnotdrinkwherewaterturnedtolava", HerdGameTests.ARENA, 500),
            herdTest("abrachiosaurusneverpickslavaasadrinkspot", HerdGameTests.ARENA, 500),
            herdTest("adilophosaurusneverpickslavaasadrinkspot", HerdGameTests.ARENA, 500),
            herdTest("agallimimusneverpickslavaasadrinkspot", HerdGameTests.ARENA, 500),
            herdTest("atriceratopsneverpickslavaasadrinkspot", HerdGameTests.ARENA, 500),
            herdTest("atyrannosaurusneverpickslavaasadrinkspot", HerdGameTests.ARENA, 500),
            herdTest("avelociraptorneverpickslavaasadrinkspot", HerdGameTests.ARENA, 500),
            herdTest("abrachiosaurusstopsitsdrinkwhenthewaterturnstolava", HerdGameTests.ARENA, 500),
            herdTest("adilophosaurusstopsitsdrinkwhenthewaterturnstolava", HerdGameTests.ARENA, 500),
            herdTest("agallimimusstopsitsdrinkwhenthewaterturnstolava", HerdGameTests.ARENA, 500),
            herdTest("atriceratopsstopsitsdrinkwhenthewaterturnstolava", HerdGameTests.ARENA, 500),
            herdTest("atyrannosaurusstopsitsdrinkwhenthewaterturnstolava", HerdGameTests.ARENA, 500),
            herdTest("avelociraptorstopsitsdrinkwhenthewaterturnstolava", HerdGameTests.ARENA, 500),
            machineTest("partsplaceonlyinorder", 20),
            machineTest("breakinganypartdropsslotsonceandparts", 20),
            machineTest("creativebreakdropsslotsbutnoparts", 20),
            machineTest("orphanpartremovesitself", 20),
            machineTest("brokenmachinepartsbuildanother", 20),
            machineTest("breakingonemachineleavesitsneighbour", 20),
            machineTest("machinegivesnocomparatorsignal", 40),
            machineTest("asavedpartsvaluebeyondthedefinitionloads", 20),
            machineTest("asavedslotcountthatdiffersloadsandresizes", 20),
            machineTest("useonanypartopensthemasterscreen", 20),
            machineTest("unfinishedmachineopensnoscreen", 20),
            machineTest("offhandpartgoesonanunfinishedmachine", 20),
            machineTest("screencloseswhenblockbreaksorplayerleaves", 20),
            machineTest("twoplayersonemachine", 20),
            machineTest("shiftclickmovestotherightslots", 20),
            machineTest("menuslotcountequalsthelayout", 20),
            machineTest("hopperonapartreachesthemaster", 140),
            machineTest("hoppercannotpushintotheoutputorpullthechip", 60),
            machineTest("generatoronanypartfillsthemachine", 20),
            machineTest("fluidentersthroughapart", 20),
            machineTest("apartwithnomasteroffersnothing", 20),
            machineTest("machinedrawspoweronlywhileitworks", 320),
            machineTest("nopowernoprogress", 300),
            machineTest("emptymachinerunsnolookup", 340),
            machineTest("outputfullstopsthemachine", 60),
            machineTest("idlemachinesendsnopacketsandusesthestaticmodel", 140),
            machineTest("workingmachinesyncsonedgesonly", 320),
            machineTest("activelookendssixtyticksafterwork", 300),
            machineTest("updatetagroundtripkeepseveryrenderedfield", 140),
            machineTest("menuprogressispermille", 140),
            machineTest("updatetagholdsnoslots", 20),
            machineTest("goldchipoverironreturnstheironchip", 20),
            machineTest("anaddedpartandanupgradeplaytheplacesound", 20),
            machineTest("slotandrightclickgivethesametierandlook", 40),
            machineTest("afasterchipdrawsmore", 40),
            machineTest("shiftclickmovesonechiponly", 20),
            machineTest("upgradeslotrefusesotheritems", 20),
            machineTest("takingtheupgradeoutreturnstobasetier", 260),
            machineTest("afullinventorydropstheoldupgrade", 20),
            machineTest("anoutagestopsthemachineafterthegrace", 60),
            machineTest("halfpowerrunsathalfspeedandsyncsonedges", 260),
            machineTest("powerlosspuffssmokeandgoesdark", 140),
            machineTest("soundsplayonedgesonly", 320),
            machineTest("faultbitshowsinthemenu", 20),
            machineTest("atestmachinetaskstartedataprogressfinishesaftertherestofitsrun", 80),
            machineTest("atestmachinehearseachtaskadvanceonceonapaidtickalsoonthelastone", 60),
            machineTest("atestmachinehearsnoadvanceinanunpaidtick", 80),
            machineTest("atestmachinewithanintermittentsupplyhearsonlythepaidticks", 80),
            machineTest("atestmachinethatneedsatickgetsanedgecheckoneachtickandelsenone", 120),
            machineTest("atestmachineadjustsitslookstateonlyonachange", 80),
            // The Incubator on the machine framework (F1.8 Task 10).
            machineTest("theincubatorpartsgoononlyintheirorder", 40),
            machineTest("anunfinishedincubatoropensnoscreenandtakesnothingfromahopper", 100),
            machineTest("thecreativepairplacesafullincubator", 40),
            machineTest("asurvivalbreakofanycelldropstheincubatorseggsslotsupgradesandallfivepartsonce", 100),
            machineTest("breakingoneincubatorleavesitsneighbourwhole", 100),
            machineTest("anincubatoregggoestothespotoftheclick", 40),
            machineTest("atentheggisrefusedbytheincubator", 40),
            machineTest("aneggintheleavesisplaced", 40),
            machineTest("aneggthatcutsanotherisrefused", 40),
            machineTest("aplaceundertheslotsorthechipisrefused", 40),
            machineTest("arefusedeggleavesthecursorthebedandthegaugeastheywere", 40),
            machineTest("apacketwithanothermenuidplacesnothing", 40),
            machineTest("aspectatorplacesnothing", 40),
            machineTest("aplayeroutofreachplacesnothing", 40),
            machineTest("thesamepackettwiceplacesoneegg", 40),
            machineTest("aneggwithnogenomeoranunknownspeciesisnotplaced", 40),
            machineTest("astackthatisnounincubatedeggisnotplaced", 40),
            machineTest("twoequaleggsarebothsavedandloaded", 40),
            machineTest("ahoppertakesnoeggfromtheincubatorandputsnoneon", 200),
            machineTest("aremovedeggisgonefromtheupdatetag", 100),
            machineTest("amovedincubatoreggkeepsitsplaceitsprogressitsstallanditsturnwait", 100),
            machineTest("amoveontoaspotthatdoesnotfitchangesnothing", 40),
            machineTest("amovemayusetheroomofitsownoldspot", 40),
            machineTest("amoveofanemptyorareadyplaceisrefused", 40),
            machineTest("alatedragdoesnotmovetheeggofanotherplayer", 40),
            machineTest("anincubatoreggkeepsitsnumberuntilanothereggcomes", 40),
            machineTest("theeggonthebedholdsitswholepercent", 200),
            machineTest("atakenegggoesonfromitspercentwhenputback", 300),
            machineTest("ahotbarswapcarriestheeggspercent", 40),
            machineTest("anoffhandswapcarriestheeggspercent", 40),
            machineTest("ashiftclickcarriestheeggspercent", 40),
            machineTest("ashiftclickintoafullinventoryleavestheegganditstask", 40),
            machineTest("apickupontoamatchingcursorstackkeepsbothpercents", 40),
            machineTest("adoubleclickcollectsnoeggwithanotherpercent", 40),
            machineTest("athrownincubatoreggcarriesitspercent", 40),
            machineTest("abundletakestheincubatorseggwithitspercent", 40),
            machineTest("abrokenincubatorseggcarriesitspercent", 40),
            machineTest("theincubatorruntimesare30and25and20and15minutes", 40),
            machineTest("anincubatorwithnobulbitemrunsatthebasetime", 40),
            machineTest("thedevbulbincubatesin200ticks", 300),
            machineTest("abulbthatgoesinkeepstheeggsshare", 40),
            machineTest("abulbthatcomesoutkeepstheeggsshare", 40),
            machineTest("abulbthatgoesinchangesthetimeleftintheegg", 40),
            machineTest("aneggthatcomeswithanewbulbholdsitsowntime", 40),
            machineTest("tenbulbswapswithnotickbetweengivenoprogress", 40),
            machineTest("bulbswapsgiveanincubatoreggnoprogressalsowithaplacementbetween", 40),
            machineTest("astackinanincubatoreggslotwaitsandistakenoutwhole", 100),
            machineTest("thedevbulbinandoutkeepstheshare", 40),
            machineTest("areloadkeepstheshare", 40),
            machineTest("nineincubatoreggsrunsidebyside", 300),
            machineTest("anincubatorrunlongerthan32767ticksshowsarisingbar", 200),
            machineTest("aprintedeggincubateswitheachcontainertier", 400),
            // Each loader's entry point registers these three.
            machineTest("apipethatonlytestsplantmatterchangesnothingintheincubator", 100),
            machineTest("apipeputsnoeggandnoupgradeintotheincubator", 40),
            machineTest("apipetakesnothingoutoftheincubator", 40),
            machineTest("theincubatortakesoneplantmatterpertickuptoitslimit", 200),
            machineTest("aunitusedduringthefilltakesnosecondleaf", 40),
            machineTest("thecontainersetsthelimitto150and200", 40),
            machineTest("twelvehundredpaidticksusetwounitswithoneeggandwithnine", 1400),
            machineTest("thelastpaidtickofaruncounts", 40),
            machineTest("nounitgoesinthetwentyticksafterapowerloss", 200),
            machineTest("withanintermittentsupplyonlythepaidticksdrain", 2600),
            machineTest("plantmatterdoesnotfallwithnoegg", 200),
            machineTest("arefillfromtheslotcomeswhenaunitisusedandtheintakecountrises", 40),
            machineTest("withnoplantmattertheeggsstallandthefaultisraised", 100),
            machineTest("thebeddingflagfollowsthegauge", 200),
            machineTest("anincubatoreggstalledfor5minutesdiesandonestalledfor4lives", 100),
            machineTest("astalledeggthatadvancesagainstartsitscountatzero", 100),
            machineTest("theticksofgraceafterapowerlosscountasstalled", 100),
            machineTest("awaitingincubatorwithnoplantmatterstillcountsitsstall", 200),
            machineTest("anincubatorwithnoeggasksfornotick", 200),
            machineTest("astallcountsurvivesasaveinthemiddleofthestall", 1200),
            machineTest("theincubatorpaysitskeyoneachincubatingtick", 40),
            machineTest("withnopowertheincubationkeepsitsprogress", 200),
            machineTest("theincubatorslightfollowsitspoweranditsbulb", 40),
            // A change of the server file wakes every machine, and other tests count the checks of
            // one that sleeps: each of these two has its own batch.
            configuredMachineTest("ashorterrunintheconfigkeepstheshareofastalledegg", 40),
            configuredMachineTest("aconfigchangereachesanidleincubator", 100),
            machineTest("theincubatorslightchangesonlyonachange", 300),
            machineTest("abulbandacontainergointotheincubatorbyhandandbyslot", 40),
            machineTest("theincubatorsbulbandcontainersurviveareload", 40),
            machineTest("asmallercontainertakesnoplantmatteraway", 40),
            machineTest("adyeontheincubatorsdomecoloursonlytheglass", 40),
            machineTest("adyeonthepedestalcoloursonlythebody", 40),
            machineTest("bothincubatorcolourssurviveareload", 40),
            machineTest("awetspongeclearstheincubatorsglassandleavesthebody", 40),
            machineTest("adyeneveropenstheincubatorscreen", 40),
            machineTest("theincubatorsupdatetagroundtripkeepseveryrenderedfield", 40),
            machineTest("theincubatorslamptierissyncedwithitsbulb", 40),
            machineTest("anincubatorwithnopowerisdarkandpuffssmoke", 100),
            machineTest("anidleincubatorsendsnosync", 200),
            machineTest("anincubatingincubatorsendsnosyncbetweenitsedges", 400),
            machineTest("eachstateofthetableshowsonarealincubator", 40),
            machineTest("theincubatorscreencloseswhentheincubatorisbrokenorfaraway", 40),
            machineTest("theincubatormenusendsthegaugethelimitthestateandtheintake", 40),
            machineTest("adeadeggbesideawaitingeggshowsnoplantmatterfirstandeggdiedaftertherefill", 40),
            machineTest("anincubatorslotemptiedwithnoupdatemakesnoegg", 40),
            // The Incubator's arm and lid (F1.8 Task 12). Three tests set the ticks between two
            // turns in the server file, which every Incubator reads, so each has its own batch.
            configuredMachineTest("theincubatorarmturnstheeggthatwaitedlongestfirst", 500),
            configuredMachineTest("anincubatoreggisdueafteritsintervalofincubatedticks", 500),
            configuredMachineTest("achainturnseacheggoncealsowithashortinterval", 600),
            machineTest("astalledeggcomesnonearertoitsturn", 2400),
            machineTest("equalwaitsarepickedbythelevelsrandom", 40),
            machineTest("aneggthatdoesnotincubateisnotdue", 200),
            machineTest("thearmsearchesagain75ticksafterareturnbegan", 400),
            machineTest("ninedueincubatoreggstakeonechainof1035ticks", 1200),
            machineTest("therollsignflipsinachain", 500),
            machineTest("aturnadds180degreestotheeggsspinandsetsitswaittozero", 400),
            machineTest("anincubatoreggtakenoutduringitsturnmakesthearmreturnatonce", 300),
            machineTest("aneggputintotheplaceofatakenegginthesametickgetsnoturn", 400),
            machineTest("amovedeggendsitsturn", 300),
            machineTest("aneggthatdiesduringitsturnmakesthearmreturn", 200),
            machineTest("aturnthatbeganrunsonwithnopower", 500),
            machineTest("theincubatorlidisupforanopenscreenforaturnandfor50ticksofthereturn", 500),
            machineTest("thelidisfullyupbeforethearmturns", 100),
            machineTest("aturnwiththelidalreadyupstartswithitsturnatonce", 100),
            machineTest("thelidgoesdownonlywhenthearmisatrest", 400),
            machineTest("onesyncgoesoutateachpickandnonebetween", 700),
            machineTest("anincubatoratrestwithnodueeggasksfornotickofthearm", 300),
            machineTest("aworldreloadkeepseachincubatoreggsturnwaitandspin", 1200),
            machineTest("anincubatorreloadedinthemiddleofaturngoesonfromthegametime", 300),
            machineTest("areturnwithnopowersurvivesasaveandareload", 1200),
            machineTest("areloadedincubatorwithanopenlidplaysnomotion", 200),
            machineTest("twoclientcopiesofoneincubatorgivethesamearmandlidatthirtyand144framespersecond", 500),
            machineTest("eachincubatorstateplaysitsownsoundevent", 200),
            machineTest("eachmoveoftheincubatorarmisheardonce", 500),
            machineTest("areloadedincubatorwithanopenlidplaysnolidsound", 300),
            machineTest("areloadedincubationplaysnostartsound", 40),
            machineTest("aturnfromaworldwithalatergametimestartsagain", 300),
            machineTest("anequaleggafteraremovalwithnoupdategetsnoturn", 300),
            // Registered by GeneTestInit.
            machineTest("afinishedincubatoreggkeepsitsgenomeanditshiddencolours", 40),
            machineTest("aforcedfailureleavesacrackedartificialeggatitsspot", 40),
            machineTest("arolloverthechancegivestheincubatedegg", 40),
            machineTest("aneggofacleangenomeneverfails", 40),
            machineTest("apartcelloutsidethefootprintisafullcube", 20),
            // Environments of their own: the tests set the static machine network lookup.
            new TestEntry("tabslinkmachinesofonenetwork", HerdGameTests.ARENA, 40,
                    environment("tabslinkmachinesofonenetwork"), true),
            new TestEntry("alockedmachinetabkeepstheopenmenu", HerdGameTests.ARENA, 20,
                    environment("alockedmachinetabkeepstheopenmenu"), true),
            machineTest("creativeitemsplaceafullmachine", 20),
            // Pick block on a placed machine (F1.4 Task 18c).
            machineTest("everycellofamachinepicksitsassembleditem", 20),
            machineTest("apartcellwithnomasterpicksnothing", 20),
            machineTest("apickwithdataplacesanemptymachine", 20),
            machineTest("rigfillsthemachine", 20),
            // An environment of its own: the test turns the static turbo on.
            new TestEntry("turbofinisheseachjobintwentyticks", HerdGameTests.ARENA, 40,
                    environment("turbofinisheseachjobintwentyticks"), true),
            machineTest("anentityinthepartsspaceblocksthepart", 20),
            machineTest("aloadedmachineplaysnoedgeagain", 100),
            machineTest("acellgonewhilethemasterwasunloadedbreaksthemachine", 20),
            // An environment of its own: a reload empties the lookup caches of every machine.
            new TestEntry("areloadwakesanidlemachineonce", HerdGameTests.ARENA, 60,
                    environment("areloadwakesanidlemachineonce"), true),
            machineTest("abaseonlymachinedoesnowork", 60),
            machineTest("abaseonlymachinetakesnoitems", 80),
            machineTest("abaseonlymachinetakesnoenergy", 20),
            machineTest("abaseonlymachinetakesnofluid", 20),
            machineTest("amachinewithnopowerstaysdark", 120),
            machineTest("astalledmachineshowsnopower", 100),
            machineTest("amachinewithacellabovetheworldisremoved", 20),
            machineTest("thelastpartclearsthehint", 20),
            new TestEntry("farpoststayspoweredwhenthebottomrowiscut", HerdGameTests.ARENA, 100,
                    GameTestEnvironments.DEFAULT_KEY, true),
            machineTest("onlythepoweredtopofapostgiveslight", 20),
            machineTest("apoweredpostlightstheairbesideitstop", 60),
            // Power networks (F1.11), registered by PowerTestInit. The two that count the
            // manager's rebuild passes have an environment of their own each.
            machineTest("aplacedconduitjoinsthenetworknexttoit", 20),
            machineTest("thelargestnetworkadoptstheothers", 20),
            machineTest("aremovedconduitsplitsthenetworkatthenexttick", 20),
            new TestEntry("twentyconduitsinonetickmakeonerebuild", HerdGameTests.ARENA, 20,
                    environment("twentyconduitsinonetickmakeonerebuild"), true),
            new TestEntry("sixtyidleconduitsrunnotick", HerdGameTests.ARENA, 140,
                    environment("sixtyidleconduitsrunnotick"), true),
            machineTest("amachineorageneratornexttoaconduitisonitsnetwork", 20),
            machineTest("aconduitarmrunsintoabasicgeneratoronly", 20),
            machineTest("abrokenmemberleavesitsnetwork", 100),
            machineTest("anetworkneverloadsachunk", 300),
            // The 5-second rule (F1.11), registered by GameTestInit.
            machineTest("amachinerunsfivesecondsonitsowncharge", 160),
            machineTest("anyrealfillstartsthefivesecondsagain", 220),
            machineTest("asimulatedfilldoesnotcount", 160),
            machineTest("afedmachineneverstops", 260),
            machineTest("anidlemachinecountsnothing", 340),
            machineTest("theunfedcountsurvivessaveandload", 140),
            machineTest("powerbackstartsthemachineagain", 280),
            // Power networks (F1.11 Task 3, fix round 1), registered by PowerTestInit.
            machineTest("afeedernexttoageneratorjoinsandleavesitsnetwork", 20),
            machineTest("areloadedchunkrejoinsitsnetworkinonepass", 300),
            // The 5-second rule (F1.11), registered by GameTestInit. Environments of their own
            // (CONFIG_ENVIRONMENTS): each sets a power config value that every machine reads.
            new TestEntry("afullbufferneverstopsafedmachine", HerdGameTests.ARENA, 260,
                    environment("afullbufferneverstopsafedmachine"), true),
            new TestEntry("amachinethatdrawsnothingneverstops", HerdGameTests.ARENA, 260,
                    environment("amachinethatdrawsnothingneverstops"), true),
            // The Basic and Creative Generators (F1.11 Task 4), registered by GameTestInit.
            machineTest("onecoalburnsfor1600ticksat200fepertick", 40),
            machineTest("thegeneratorburnswithafullbufferandnoload", 60),
            machineTest("anyfurnacefuelburnsandotheritemsdonot", 40),
            machineTest("generatorenergyandburntimesurvivesaveandload", 40),
            machineTest("largegeneratorbaseloadsanf111save", 20),
            machineTest("largegeneratorbasekeepsunknowncompoundkeys", 20),
            machineTest("largegeneratorbasesyncsthelititemtimesandnofuelstack", 20),
            machineTest("largegeneratorbasesyncswhenthenextsameitemlights", 20),
            machineTest("largegeneratorbaseplaysitssoundsatitsblock", 20),
            machineTest("largegeneratorbasefeedsanewcablewithin20ticks", 40),
            machineTest("largegeneratoritemplacessixteencellsineachfacing", 20),
            machineTest("largegeneratorneedsallsixteencellsfree", 20),
            machineTest("largegeneratorisrefusedbyanentityinanycell", 20),
            machineTest("largegeneratorisrefusedaroundtheplayer", 20),
            machineTest("largegeneratorisrefusedatthebuildheightandtheworldborder", 20),
            machineTest("largegeneratorbreakswholefromeachcellwithoneitemandthefuelonce", 20),
            machineTest("largegeneratorcreativebreakdropsnoitembutthefuel", 20),
            machineTest("largegeneratorexplosiondropsatmostoneitem", 20),
            machineTest("largegeneratorleavesthegeneratorbesideitwhole", 20),
            machineTest("largegeneratorcorefindsagapafteraloadandbreaksonce", 20),
            machineTest("largegeneratororphancellgoesatitsnextuse", 20),
            machineTest("largegeneratortakesfuelfromahopperonapartcell", 60),
            machineTest("largegeneratorpartgivesnoslotwithoutaloadedcore", 20),
            machineTest("largegeneratorgivesenergythroughapartcell", 20),
            machineTest("largegeneratorjoinsonenetworkwithonesourcefromanycell", 20),
            machineTest("largegeneratorgetsthelongconduitarmatanycell", 20),
            machineTest("largegeneratorgivesnocomparatorsignal", 20),
            machineTest("largegeneratorpartshowsthecoreshoverlines", 20),
            machineTest("largegeneratorhidesfromadisabledbridgelookup", 20),
            machineTest("largegeneratorstartsoff", 5),
            machineTest("largegeneratorpumpclickstartsitattick63", 65),
            machineTest("largegeneratorignoresaclickwhilestarting", 65),
            machineTest("largegeneratorsecondclickswitchesitoff", 66),
            machineTest("largegeneratorignoresaclickintheoffstroke", 17),
            machineTest("largegeneratorsneakclickpumps", 5),
            machineTest("largegeneratorkeepseachstateacrossareload", 67),
            machineTest("largegeneratorendsasavedstartatitsowntick", 65),
            machineTest("largegeneratorupdatetagservesafreshclient", 67),
            machineTest("largegeneratorsyncsastateedgeonceatthenexttick", 5),
            machineTest("largegeneratorrepairsfutureoffclocks", 18),
            machineTest("largegeneratorrepairsfuturestartingclocks", 66),
            machineTest("largegeneratormakes800fepertick", 13),
            machineTest("largegeneratorburnsonecoalfor3200ticks", 6),
            machineTest("largegeneratorbufferstopsat80000", 5),
            machineTest("largegeneratorburnsitsslotsinreadingorder", 6),
            machineTest("largegeneratortimeawayburnsfuelandmakesnoenergy", 5),
            machineTest("largegeneratoremptyslotleavesnofuelkey", 5),
            machineTest("largegeneratorruns80postsandridesat81", 5),
            machineTest("largegeneratorpays396feedsthentrips", 400),
            machineTest("largegeneratorstaystrippeduntiltwopumpclicks", 182),
            machineTest("largegeneratordoesnottripwhentheloadfallsintime", 17),
            machineTest("largegeneratordropsitsrideflagwhenthenetworkisbuiltagain", 7),
            machineTest("largegeneratorridefollowsarisingload", 5),
            machineTest("largegeneratorridelastswhiletheconsumerstakelittle", 602),
            machineTest("largegeneratorsyncsitsenergyevery4ticksonaride", 29),
            machineTest("largegeneratordoorandmenuagreeonthestoredenergy", 6),
            machineTest("largegeneratorextrasequaltheneedwithtworiders", 203),
            machineTest("largegeneratorridegivesnoextratoanoutsidecable", 6),
            machineTest("largegeneratorandbasicpay1000and200andtriptogether", 400),
            machineTest("largegeneratorriderwithoutfuelgivesnoreserveandshowsnofuel", 5),
            machineTest("largegeneratordoesnottripattheendofitsfuel", 5),
            machineTest("largegeneratorthatisoffisnottrippedanditsbufferisheld", 5),
            machineTest("largegeneratorthatstartsjoinsatrippednetwork", 66),
            machineTest("largegeneratorridesanoverloadinitspoweronshow", 100),
            machineTest("largegeneratorreloadinaridedecidesagain", 5),
            machineTest("largegeneratorcreativekeepsthenetworkpowered", 5),
            configuredMachineTest("largegeneratortripsdisabledduringridesharessupply", 6),
            machineTest("largegeneratorridepaysforcopperandgold", 5),
            machineTest("largegeneratortripkeepsitslinepriceuntilanothersourcejoins", 44),
            machineTest("largegeneratorsmallreservetripswithoutpaying", 5),
            machineTest("largegeneratorkepttripletsanotherride", 5),
            machineTest("largegeneratorkepttripholdsanoffneighbour", 204),
            machineTest("largegeneratorjoinsatrippedbasicandtripsatonce", 5),
            machineTest("largegeneratoroffbufferdelaysreserveuse", 5),
            machineTest("largegeneratorstoppedriderdrainsalone", 5),
            machineTest("largegeneratorstoppedriderisheldbythebasic", 5),
            machineTest("largegeneratorsecondstartendstheride", 66),
            machineTest("largegeneratorsharedconsumerstayspowered", 5),
            machineTest("largegeneratorrideendswithnotriponanopennetwork", 700),
            machineTest("largegeneratorridewaitsingridmemory", 700),
            machineTest("largegeneratorquietmixedgridkeepsitspathsandsums", 700),
            machineTest("largegeneratoropensitsownmenubesidethepump", 5),
            machineTest("largegeneratormenuhas26dataslotsonbothsides", 5),
            machineTest("largegeneratormenubuttonpumps", 65),
            machineTest("largegeneratormenumovesfuelwithshiftclickandrefusesstone", 5),
            machineTest("largegeneratormenushowsvaluesabove65535", 5),
            machineTest("largegeneratormenushowsthehold", 5),
            machineTest("largegeneratormenufueltimeusestheserversfactor", 5),
            machineTest("largegeneratorplaysitsownsoundeventsatitscentre", 145),
            machineTest("largegeneratorcraftsinagrid", 5),
            machineTest("largegeneratorstartsonthedirectline", 66),
            machineTest("largegeneratortripsonstartabove800", 66),
            machineTest("largegeneratorshowschargebeforefirsttick", 5),
            machineTest("largegeneratorhoveruseshours", 5),
            machineTest("largegeneratortakesadyeandusesone", 5),
            machineTest("largegeneratorsamecolourusesnodye", 5),
            machineTest("largegeneratorcreativeplayerkeepsthedye", 5),
            machineTest("largegeneratoradventureplayerchangesnothing", 5),
            machineTest("largegeneratorlockrefusesthedye", 5),
            machineTest("largegeneratordyeonthepumpdoesnotswitchit", 5),
            machineTest("largegeneratordyeonanycellcoloursthecore", 5),
            machineTest("largegeneratordyeopensnomenu", 5),
            machineTest("largegeneratorwetspongeclearsthecolourandstayswet", 5),
            machineTest("largegeneratorkeepsitscolouracrossareload", 5),
            machineTest("largegeneratorcolourisintheupdatetagandclearsthere", 5),
            machineTest("largegeneratordyeleavesthecreativegeneratoralone", 5),
            machineTest("largegeneratorbasesavespastanunencodablefuelstack", 20),
            machineTest("largegeneratorbaseshiftclickstopsafteronemove", 20),
            machineTest("largegeneratorbaseshiftclickfillsseveralfuelslots", 20),
            machineTest("largegeneratorbasepushestoanewcableonthenexttick", 20),
            machineTest("theupdatetagholdsnofuelandnoburntime", 40),
            machineTest("aburninggeneratorislitandgiveslight13", 60),
            machineTest("anemptygeneratorisnotlitandgivesnolight", 40),
            machineTest("anidlegeneratorsendsnoblockupdate", 130),
            machineTest("ageneratorgivesnocomparatorsignal", 40),
            machineTest("abrokengeneratordropsitsfuel", 20),
            machineTest("anoffgeneratorburnsnothing", 1200),
            machineTest("sneakuseswitchesthegeneratorandplainuseopensthescreen", 20),
            machineTest("adyecoloursabasicgeneratorandopensnoscreen", 20),
            machineTest("thesamecolourusesnodyeonabasicgenerator", 20),
            machineTest("acreativeplayerlosesnodyeonabasicgenerator", 20),
            machineTest("anadventureplayercannotdyeabasicgenerator", 20),
            machineTest("abasicgeneratorkeepsitscolouracrossareload", 20),
            machineTest("awetspongeclearsabasicgeneratorandstayswet", 20),
            machineTest("thecreativegeneratortakesnodyeandopensitsscreen", 20),
            machineTest("abasicgeneratorscolourreachestheclientintheupdatetag", 20),
            machineTest("aclearedbasicgeneratorcolouralsoclearsintheupdatetag", 20),
            machineTest("theswitchsurvivessaveandload", 20),
            machineTest("asavewithoutthekeyloadsswitchedon", 20),
            machineTest("anoffcreativegeneratormakesnoenergy", 40),
            // The Basic Generator's smoke (F1.11 Task 12), registered by GameTestInit.
            machineTest("aburninggeneratorpuffssmokeevery40ticks", 120),
            machineTest("anemptygeneratorpuffsnosmoke", 120),
            // Energy flow (F1.11 Task 5), registered by PowerTestInit.
            machineTest("onebasicgeneratorrunsthestarterlab", 220),
            configuredMachineTest("fuelendstopsthelabafterthegeneratorbuffer", 160),
            machineTest("achargedmachinestopsfivesecondsafterthenetworklosespower", 260),
            configuredMachineTest("runningmachinesgettheirdrawbeforeanybuffercharges", 60),
            machineTest("leftoverchargesmachinebuffersbeforethegeneratorbuffer", 60),
            machineTest("chargingabufferdoesnottripthegenerator", 40),
            machineTest("aconduitonanypartpowersthemachine", 60),
            machineTest("ahalfbuiltmachineonalivenetworktakesnoenergy", 40),
            machineTest("anidlemachineonalivenetworkshowsthepowereddot", 40),
            configuredMachineTest("energyisneithermadenorlost", 120),
            machineTest("anidlenetworkcomputesnosums", 130),
            machineTest("anoffgeneratorstillemptiesitsbufferintothenetwork", 260),
            machineTest("ageneratorbesideafencepostpowersit", 40),
            machineTest("anoldmachinecorethatcomeslaterisfed", 40),
            machineTest("arefusedsharestaysinthegenerator", 40),
            // Overload, flicker guard and hover lines (F1.11 Task 6), registered by
            // PowerTestInit. overloadtripsoffsharesthesupply has an environment of its own
            // (CONFIG_SWITCH_ENVIRONMENTS): it sets power.overload_trips, which every network reads.
            machineTest("asecondpaddocktripseverygenerator", 40),
            machineTest("atrippedgeneratorkeepsitsfuel", 40),
            machineTest("removingloadstartsthegeneratoragain", 40),
            machineTest("asecondgeneratorstartsbothagain", 40),
            machineTest("nofuelisnopowernotoverload", 40),
            new TestEntry("overloadtripsoffsharesthesupply", HerdGameTests.ARENA, 40,
                    environment("overloadtripsoffsharesthesupply"), true),
            machineTest("anetworkatitslimitdoesnotflipeverytick", 220),
            configuredMachineTest("thehoverloadlinefollowsthenetwork", 60),
            machineTest("switchingofftheonlygeneratorisnotanoverload", 40),
            machineTest("switchingoffoneoftwogeneratorstripstheother", 40),
            machineTest("switchingageneratoronstartsatrippednetworkagain", 40),
            machineTest("atripholdsthebufferofanoffgenerator", 40),
            machineTest("thehoverstateofanoffgeneratorisoff", 20),
            machineTest("thefuellinecountsthelititemandtheslot", 140),
            // Grid memory and the catch-up burn (F1.11 Task 7), registered by PowerTestInit.
            configuredMachineTest(
                    "memberskeeptheirpowerstatewhilethegeneratorchunkisunloaded", 1200),
            machineTest("amachinestopsfivesecondsafteritsgeneratorchunkunloads", 1200),
            machineTest("anetworkwithnogeneratorandnoopenendgoesdark", 1200),
            machineTest("aloadedchunkjoinsitsnetworkinonebatch", 1200),
            machineTest("anoffgeneratorburnsnothingwhileitschunkisaway", 1200),
            configuredMachineTest("ageneratorwhosechunkdoesnottickcountsasaway", 1200),
            machineTest("aswitchonorarestartburnsnofuelforthetimebefore", 140),
            machineTest("aconsumerontwonetworksstayspoweredwhileeitherispowered", 80),
            // Fuel changes and the hover key (F1.11 Task 6, fix round 1), registered by
            // PowerTestInit.
            machineTest("anemptygeneratorthatgetsfuelstartsatrippednetwork", 40),
            machineTest("refuellinganemptytrippedgeneratorstartsthenetworkagain", 40),
            machineTest("takingthefuelofatrippedgeneratorendstheoverload", 40),
            machineTest("thehoverkeychangesonceasecondatmost", 80),
            machineTest("aconsumerleftonnonetworkgoesunpowered", 100),
            machineTest("afullpoweredconsumerfromasavedrainsagain", 60),
            configuredMachineTest("anetworkwithanawaygeneratordoesnottrip", 1200),
            // Generator screen (F1.11 Task 10), registered by PowerTestInit.
            machineTest("thegeneratortitleisitsblockname", 20),
            machineTest("thegeneratormenusyncsburnandenergy", 40),
            machineTest("thescreenbuttonswitchesthegeneratorontheserver", 20),
            // Grid memory at a chunk edge (F1.11 Task 7), registered by PowerTestInit.
            machineTest("aconsumeratanunloadedchunkedgekeepsitsflag", 200),
            // Machine tabs from the power networks (F1.11 Task 8), registered by PowerTestInit.
            machineTest("tabsfollowtheconduitnetwork", 20),
            machineTest("ageneratoralonelinksthemachinesthattouchit", 20),
            machineTest("acutconduitunlinksthemachines", 40),
            machineTest("alinkedmachinebeyondeightblocksisoutofreach", 20),
            machineTest("amachineonnonetworkhasnotabs", 20),
            machineTest("amachineontwonetworkslinksthemachinesofboth", 20),
            // The kept tab lists (F1.11 Task 8, fix round 1), registered by PowerTestInit.
            machineTest("amachinethatjoinsthenetworkshowsatthenextask", 20),
            machineTest("alistfoundwhileamachinechunkisawayisnotkept", 200),
            // Other mods' cables (F1.11 Task 9), registered by PowerTestInit.
            machineTest("anoutsidecablepowersamachine", 260),
            machineTest("anoutsidecabletakesthefulloutput", 40),
            machineTest("anoutsidecablecannotfillaconduitorapost", 40),
            machineTest("anoutsidecablecannotdrainamachine", 40),
            machineTest("atrippedgeneratorgivesnothingtoacable", 40),
            configuredMachineTest("runningmachinesgettheirdrawbeforeanoutsidecable", 120),
            // The generator's sound events (F1.11 Task 13), registered by GameTestInit.
            machineTest("eachgeneratorstateplaysitsownsoundevent", 200),
            // The final fix pass (F1.11), registered by PowerTestInit. The zero buffer has its
            // own environment (CONFIG_ENVIRONMENTS): it sets power.basic_buffer_fe to 0.
            configuredMachineTest("acreativegeneratornevertrips", 40),
            new TestEntry("azerogeneratorbufferstoresandoffersnothing", HerdGameTests.ARENA, 60,
                    environment("azerogeneratorbufferstoresandoffersnothing"), true),
            // The core stat genes (F1.5 Task 6), registered by GameTestInit. Each has a dinosaur,
            // and areloadrebuildsonce replaces the species records, so each runs alone.
            speciesTest("athirtypercentspeededitchangesthemovementspeedattribute"),
            speciesTest("ahealtheditchangesmaximumhealth"),
            speciesTest("asecondrebuildwithanunchangedstampwritesnothing"),
            speciesTest("anuneditedanimalkeepstodaysstatsandsize"),
            speciesTest("areloadrebuildsonce"),
            speciesTest("asizeeditscalestheanimal"),
            // The stat rebuild with no gene data (F1.5 Task 6, fix round 1), registered by
            // GeneTestInit; it empties the static gene table, so it runs alone.
            speciesTest("anemptygenetablestillgivesthespeciesstatsandsize"),
            // The need, behaviour, breeding and survival genes (F1.5 Task 7), registered by
            // GameTestInit. Each has a dinosaur, so each runs alone.
            speciesTest("anenergyeditchangesthestaminamaximum"),
            speciesTest("athirstdonorchangesthethirstfall"),
            speciesTest("astomachdonorchangesthehungerfall"),
            // Fifteen animals form a herd: the time of the twenty-animal herd test.
            herdTest("aherdsizeeditchangesthegroupcapacity", HerdGameTests.ARENA, 1200),
            speciesTest("aheateditcutsfiredamage"),
            speciesTest("animmunityeditshortenspoison"),
            speciesTest("afertilityeditchangesthefertilityattribute"),
            // The jump needs headroom: the forest template is 11 blocks high, the arena 5.
            new TestEntry("themaximumjumpeditclearsthelowpostandnotthehighpost",
                    HerdGameTests.FOREST, SPECIES_TEST_TICKS,
                    environment("themaximumjumpeditclearsthelowpostandnotthehighpost"), true),
            speciesTest("alargespeciesgainsnojump"),
            new TestEntry("thehighestjumplandswithnofalldamage", HerdGameTests.FOREST,
                    SPECIES_TEST_TICKS, environment("thehighestjumplandswithnofalldamage"), true),
            speciesTest("theaggressionintelligencetrustandoxygeneditsreachtheirattributes"),
            // The balance of intelligence, bird DNA and speed (F1.5b Task 10), registered by
            // GameTestInit. The egg test sets a value of the server file, so each runs alone.
            speciesTest("aspeededitkeepshealthandlowersstamina"),
            speciesTest("theeggandtheanimalreadonevalue"),
            speciesTest("everychickenandparrotvariantcountsathalf"),
            // The natural heal and the health regen gene (F1.5b Task 15, D922), registered by
            // GameTestInit. Both replace the species records, so each runs alone.
            speciesTest("aregengenehealssooner"),
            speciesTest("ananimalwithnoaistillheals"),
            // The hatch roll (F1.5 Task 8), registered by GameTestInit. Each has a dinosaur, and
            // the high-risk test sets a risk number of the server file, so each runs alone.
            speciesTest("twoeggsofonegenomehatchanimalswithdifferentvalues"),
            speciesTest("ahighriskgenomehatchesariskbehaviourattheconfiguredchance"),
            speciesTest("thedebugsticknamestheriskbehaviour"),
            speciesTest("aneggitemcarriesnorolledvalue"),
            // Task 8, fix round 1: a carnivore's pack size reader, and a bred young's own roll.
            speciesTest("apacksizeeditchangesavelociraptorpackcapacity"),
            speciesTest("abredyoungrollsitsownvalues"),
            // The colour rules of the hatch (F1.5b Task 20), registered by GameTestInit. The
            // family test replaces a species record, so each runs alone.
            speciesTest("alabclonehasnotwolayersofthesameshade"),
            speciesTest("abredyoungneverrunsthefamilydraw"),
            speciesTest("abredyoungkeepstwocloseinheritedcolours"),
            speciesTest("ananimalsavedbeforeloadswithitscolours"),
            // Placed eggs run alone. A blocked or refused hatch retries after 100 ticks.
            speciesTest("usinganeggonatopfaceplacesoneeggandtakesoneitem"),
            speciesTest("aneggwithnogenomeisnotplacedandstaysinthehand"),
            speciesTest("aneggonafenceisnotplacedandstaysinthehand"),
            speciesTest("thehatchtimeistheplacingtimeplustwelvehundredticks"),
            speciesTest("aplacedegghatchesbyitselfatitshatchtickandnotthetickbefore"),
            speciesTest("apinnedegggivesonebabywithitspinneduuidandnoegg"),
            speciesTest("completehatchnowhatchesbeforethehatchtime"),
            speciesTest("asecondcallafterahatchafailureabreakoraremovedbabyisignored"),
            herdTest("ablockedeggstaysandhatchesonehundredticksafterthespaceclearsnotatninetynine",
                    HerdGameTests.ARENA, 300),
            speciesTest("abrachiosauruseggneedsitsrealhatchlingbox"),
            herdTest("arefusedaddkeepstheeggandtheretrygivesthesameanimal",
                    HerdGameTests.ARENA, 300),
            speciesTest("apushedeggatachunkbordergivesonebaby"),
            speciesTest("afailingeggturnsbrokencountsontheledgerandgivesnobaby"),
            speciesTest("abrokeneggneverhatches"),
            speciesTest("asavedeggloadedpastitshatchtimehatchesonitsfirsttick"),
            speciesTest("theeggkeepsitsstacktimesandbrokenflagacrosssaveandload"),
            speciesTest("aneggsavedwithoutitshatchtimewaitsafullhatchtime"),
            speciesTest("aneggsavedwithabadgenomeisinertandgivesitsstackback"),
            speciesTest("adirectplayerhitremovesaneggwithnostack"),
            speciesTest("adirectplayerhitgivestheeggbackinsurvivalandcreative"),
            speciesTest("abrokenandreplacedegghatchestheeditedanimal"),
            speciesTest("acreatureattackdestroystheeggwithnodropandnoledgerentry"),
            speciesTest("aplayersexplosiondestroystheeggwithnodrop"),
            speciesTest("aplayerhitonabrokenegggivesonecrackedartificialegg"),
            speciesTest("awalkingdinosaurpushesaplacedegg"),
            speciesTest("ahatchaddsonetothedrivesledger"),
            speciesTest("twoeggsofonegenomehatchanimalswithdifferentstatsandequalgenes"),
            speciesTest("placedeggisnobasespecies"),
            speciesTest("thelookstackisanincubatedeggwithitsmodelanddata"),
                speciesTest("theplacedeggfixturegivesonebabywithitsgenomeanditspinneduuidandnoegg"),
                speciesTest("theblockedplacedeggfixturekeepsitseggandgivesnobaby"),
                speciesTest("afterthehatchasaveandloadofeggandbabystillgivesonebabyandnoegg"),
            machineTest("theincubatormidturnfixtureloadswithitsslotsitsturntimeanditsangle", 40),
            speciesTest("thenoroomlinereachesaplayeratsevenblocksandnotatnine"),
            herdTest("ablockedeggsendsthelineateachtryandnoneafterthehatch",
                    HerdGameTests.ARENA, 300),
            speciesTest("ahatchemitsonetraceandafailedorblockedeggnone"),
            herdTest("ahatchleavesoneshellthatgoesafteritstime",
                    HerdGameTests.ARENA, 300),
            speciesTest("afailedorblockedeggleavesnoshell"),
            speciesTest("thebabystandsstillduringtheopeningandwalksafter"),
            speciesTest("ashellisnotsavedandcannotbehit"),
            speciesTest("ababysavedduringtheopeningloadsasanormalbaby"),
            speciesTest("theplacedeggtheshellandthebabyshareoneheading"),
            // The drive id and the hatch ledger (F1.5 Task 9), registered by GameTestInit. The two
            // that hatch a dinosaur run alone.
            speciesTest("ahatchreachesitsdrivethenexttimeitisinasequencer"),
            machineTest("adriveintheslotgetsanidonce", 20),
            speciesTest("agenomewithnodrivecountsnowhere"),
            machineTest("arunkeepsitsprogresswhenthedrivetakesitshatches", 80),
            // The server's check of the edit packet (F1.5 Task 10), registered by GeneTestInit.
            machineTest("aforgededitleavesthegenomeunchanged", 20),
            machineTest("anacceptededitisstoredwiththedrivesid", 20),
            machineTest("apacketwithnoopenmenuisignored", 20),
            machineTest("onlyaclickmakesagenderpicksure", 20),
            // A sure gender needs an edit slot of its own (F1.4d), registered by GeneTestInit.
            machineTest("asuregenderalwayshasaneditslotthroughrandomedits", 20),
            // The colour buttons and presets on the server (F1.5 Task 11), registered by
            // GeneTestInit.
            machineTest("anaturalrollleavesthegenomeunchanged", 20),
            machineTest("arollwiththecolourgenelockedisrefused", 20),
            machineTest("resetgivesthespeciesdefault", 20),
            machineTest("asavedpresetisonthedriveunderitsspecies", 20),
            machineTest("asavedpresetleavesthegenomeunchanged", 20),
            machineTest("apresetwiththecolourgenelockedisrefused", 20),
            machineTest("acopieddrivehasthesamepresets", 20),
            // A refused edit syncs the genome again (F1.5 Task 15, fix round 1), registered by
            // GeneTestInit.
            machineTest("arefusededitsyncsthegenomeagain", 20),
            // Edit acceptance (F1.5 Task 22). Each test that hatches animals runs alone.
            speciesTest("aneditedgenomereachesthehatchedanimal"),
            machineTest("everycontrolroundtripsthroughtheserver", 20),
            machineTest("arefusededitkeepsthelastacceptedgenome", 20),
            // A donor's swatch colours follow its variant (F1.4d A9d).
            machineTest("aswatchofthedonorsownvariantisaccepted", 20),
            machineTest("aswatchonlyanothervarianthasisrefused", 20),
            // The base keeps its least share of the mix (F1.5b Task 1).
            machineTest("aforgedmixbelowthebasefloorisrefused", 20),
            speciesTest("thehatchcountopensaneditslot"),
            speciesTest("aphenotypepickreachesthesavedhatchling"),
            // The Edit tab's view and the answer to each request (F1.5b Task 16), registered by
            // GeneTestInit. The reload test replaces the species records, so it runs alone.
            machineTest("awishofanoldversionisrefusedandgetstheview", 20),
            machineTest("astalerefusalsyncsthegenomeandtheretryisstored", 20),
            machineTest("apresetofanoldversionisrefused", 20),
            machineTest("twoeditsinarowbothpass", 20),
            machineTest("otherdrivedataraisetheversion", 60),
            machineTest("thesequencersowndrivewritesdonot", 20),
            speciesTest("adatareloadandaconfigreloadraiseit"),
            machineTest("theanswergoestothesenderonly", 20),
            machineTest("oftwoplayersthelasteditwins", 20),
            machineTest("anoversizeddonororgenemapfailsthedecode", 20),
            machineTest("thegenelistfitsitsbound", 20),
            // The colour rules of an Apply and the hidden colours (F1.5b Task 21).
            machineTest("apickwithin34issavednudged", 20),
            machineTest("afollowereditedaloneisrefused", 20),
            machineTest("anudgedswatchthenanothereditthenthedonorleaves", 20),
            machineTest("asavedpresetisresolved", 20),
            machineTest("apresetusedagainisnudgedatapply", 20),
            machineTest("aneditstorestheoldcolourashidden", 20),
            speciesTest("hiddencoloursreachtheanimalandnotracker"),
            machineTest("asyringehidesthecoloursofitsowngenome", 100),
            machineTest("noblockupdatetagholdsahiddencolour", 20),
            machineTest("twoeggswithunequalhiddencoloursdonotstack", 20),
            machineTest("ananimalsavedwithouthiddencoloursloadswithnone", 20),
            speciesTest("therigstillmakesatyrannosaurus"),
            // Right-click draws with an empty syringe (F1.2).
            machineTest("acowdrawgivesonesyringeofcowdna", 40),
            machineTest("tendrawsintentickskillatenhpcow", 40),
            machineTest("adamageofzerohurtsnoanimal", 40),
            machineTest("asyringeonanondonordoesnothing", 40),
            machineTest("atraderllamagivesllamadna", 40),
            machineTest("twoparrotcoloursgivesyringesthatdonotstack", 40),
            machineTest("acatdrawkeepsitsbreed", 40),
            machineTest("aminecartanarmorstandandaplayergivenothing", 40),
            machineTest("adinosaurgivesnothing", 40),
            machineTest("afullinventorydropsthefilledsyringe", 40),
            machineTest("atropicalfishdrawkeepsitstwocolours", 40),
            machineTest("achickeninlovegivesanembryosyringenamedchicken", 40),
            machineTest("aturtleinlovegivesanembryosyringenamedturtle", 40),
            machineTest("achickennotinlovegivesdna", 40),
            machineTest("aparrotgivesdnaonly", 40),
            machineTest("anembryodrawleavestheanimalinloveandunhurt", 40),
            machineTest("anembryodrawusesonesyringe", 40),
            machineTest("theeggprinterslotrefusesthebirdembryosyringe", 40),
            machineTest("asynthesissyringebecomesaneggwiththesamegenome", 60),
            machineTest("thesyringeslotrefusesabirdembryoanemptysyringeandadnasyringebyhand", 20),
            machineTest("ahopperputsinonlyadinoembryosyringe", 80),
            machineTest("astackofsyringeslosesoneperegg", 120),
            machineTest("withnoroomfortheemptysyringetheprintwaits", 120),
            machineTest("abirdsyringethatisintheslotneverprints", 160),
            machineTest("thedonorsurvivesasaveandload", 40),
            machineTest("asyringedrawnfromacowaddsitsdnaandcomesbackempty", 320),
            machineTest("adrawntropicalfishsyringerecordsitscolours", 320),
            machineTest("anidlesequencerthatlosespowerplaysitspowerdownsound", 80),
            machineTest("ajobthatstopsforlackofpowerplaysthepowerdownsoundonce", 80),
            machineTest("amachinewithoutscreensplaysnopowerdownwhenidle", 80),
            machineTest("adarksequencerwithchargedoesnotreplaypowerdown", 80),
            machineTest("apoweredsequencerwithheldprogressstaysanimated", 160),
            machineTest("anidlesequencerthatlosespowerisanimatedfortheturnoffthenshowstheunlitmodel", 80),
            machineTest("powerbackkeepsthesequenceranimatedforthepowerup", 80),
            machineTest("thepowerfliptimeisintheupdatetagandnotinthesave", 80),
            machineTest("asequencerwithheldprogresssendsnoupdatepertick", 160),
            machineTest("astoppedjobkeepsitsprogressinitsclock", 80),
            machineTest("thewaterlevelisintheupdatetag", 20),
            machineTest("thewaterlevelsyncsonlywhenitchanges", 40),
            machineTest("aprocessorwithastilltanksendsnoupdatepertick", 140),
            new TestEntry("arunthatuseswaterlowersthesyncedlevel", HerdGameTests.ARENA, 40,
                    environment("arunthatuseswaterlowersthesyncedlevel"), true),
            machineTest("thesavedwateramountisunchanged", 20),
            machineTest("theprocessorisdrawnbyitsrendereratidle", 140),
            machineTest("afullfishentrytakesonlynewcolours", 320),
            machineTest("loadingduringstallgracedoesnotreplaypowerdown", 80),
            machineTest("aworkingsequencersyncsitspowerflipimmediately", 80),
            machineTest("aprocessorsyncsitspowerflipimmediately", 40),
            fossilTest("everymoditemhasatooltipfamily", 20),
            fossilTest("afamilyitemcarriesitstooltipstyle", 20),
            fossilTest("therealincubatedandunincubateditemsshowtheirlines", 20),
            fossilTest("thelookstackhasanameandnotooltipline", 20),
            fossilTest("theeggtabholdsonemaleandonefemaleeggofeachofthesixspecies", 20),
            fossilTest("thednatabhasnoplacedeggtube", 20),
            fossilTest("eachincubatorupgradeitemshowsitseffectline", 20),
            caveTest("aveinmovestoacaveatthefarsideofitschunk"),
            caveTest("aveinwithnocaveinitschunkstaysburied"),
            openSkyCaveTest("aveinignoresopenskystoneandtakesthecave"),
            caveTest("amovedveinkeepsitsblockcount"),
            caveTest("amovedveinnevertakesitsownrolledplaces"),
            caveTest("aplacethespeciescannotuseisnevertaken"),
            caveTest("anamberveinmovestoacaveinitschunk"),
            caveTest("anamberveinwithnocaveinitschunkstaysburied"),
            openSkyCaveTest("anamberveinignoresopenskystone"),
            caveTest("amovedamberveinnevertakesitsownplaces"),
            caveTest("anamberplacewithnobiomegroupisnevertaken"),
            caveTest("anamberveinatthechancezeronevermoves"),
            // No ore in a structure (F1.5b Task 11), registered by GameTestInit.
            caveTest("nooreinadeserttempleoritschamber"),
            caveTest("nofossilinasandstonecolumnunderthepyramid"),
            caveTest("aveindoesnotmovetostructureair"),
            caveTest("anunloadedneighbourcountsasastructure"),
            caveTest("areferencetoastartthatisnotheldcountsasastructure"),
            caveTest("afossilatanunloadedborderreadsnoneighbour"),
            caveTest("aveinatachunkborderischecked"),
            machineTest("everyitemhasitsmodelandtexture", 20),
            machineTest("thelevelingsensorisinthecreativemenuafterthechips", 20),
            machineTest("thesensorisanupgradeofitsownkindattierone", 20),
            machineTest("noitemisnamedartificialegg", 20),
            machineTest("thecrackedartificialeggisinthecreativemenu", 20),
            machineTest("asilverfishdrawgivessilverfishdna", 40),
            machineTest("arightclickinstallsanetheritetank", 20),
            machineTest("themaxupgradedprocessorholdsanetheritetank", 20),
            // Share the single-run Processor's turbo batch to reach half a run in ten ticks.
            new TestEntry("emptyingthefossilslotclearstheprogress", HerdGameTests.ARENA, 40,
                    environment("arunmakesonetube"), true),
            machineTest("takingonefossilofastackkeepstheprogress", 20),
            machineTest("anotherfossilclearstheprogress", 20),
            machineTest("anemptyfossilslotraisesnoinputissue", 20),
            machineTest("synthesiswithadriveneedsnosample", 40),
            machineTest("synthesisthatlosesaninputsaysnoinputuntilitisback", 40),
            machineTest("theeggprintertakesonechipofastack", 20),
            machineTest("asecondchipofthesamekindstaysinthehand", 20),
            machineTest("anotherchipgivestheoldoneback", 20),
            machineTest("asecondlevelingsensorstaysinthehand", 20),
            machineTest("shiftclickmovesplantmatterintotheincubator", 20),
            machineTest("shiftclicktakesastackoutoftheincubator", 20),
            machineTest("thefossilslotissyncedforthescreen", 20),
            machineTest("acountchangemarksnosync", 20),
            machineTest("aloadedprocessorshowsitsfossil", 20),
            machineTest("thesyringetabholdsanembryosyringeofeachembryodonor", 20),
            // F1.6: the dinosaur-embryo syringe.
            machineTest("thesyringetabholdsonedinoembryosyringeperspecieswithacleangenome", 20),
            machineTest("adinoembryosyringehasnoembryocomponentanditsspeciesname", 20),
            machineTest("thetooltipshowsfullspeciesdonorseditsgenderandfailurechance", 20),
            machineTest("asyringewithabrokengenomehastheplainnameandnogenomelines", 20),
            machineTest("anolderbirdsyringewithnodonorisstillabirdembryo", 20),
            machineTest("adinoembryosyringedrawsnosample", 40),
            // F1.4d A9a: the variants of the animals that a syringe draws from.
            machineTest("awolfdrawrecordsitsvariant", 40),
            machineTest("acowdrawrecordsitsvariant", 40),
            machineTest("apigdrawrecordsitsvariant", 40),
            machineTest("achickendrawrecordsitsvariant", 40),
            machineTest("afrogdrawrecordsitsvariant", 40),
            machineTest("anaxolotldrawrecordsitsvariant", 40),
            machineTest("arabbitdrawrecordsitsvariant", 40),
            machineTest("amooshroomdrawrecordsitsvariant", 40),
            machineTest("asheepdrawrecordsitsvariant", 40),
            machineTest("adyedsheepdrawrecordsnovariant", 40),
            machineTest("ahorsedrawrecordsitsvariant", 40),
            machineTest("allamadrawrecordsitsvariant", 40),
            machineTest("ahorsedrawrecordscoatandmarking", 40),
            machineTest("allamawithacarpetandachestrecordsonlyitscoat", 40),
            machineTest("adonkeywithachestrecordsnovariant", 40),
            machineTest("atraderllamadrawgivesallamasamplewithitscoat", 40),
            machineTest("aparrotandacatdrawkeeptheiroldvariantids", 40),
            machineTest("thetooltipnamesthevariantforaregistryidandforanenumid", 40),
            machineTest("thevariantlistsmatchthegame", 40),
            machineTest("ananimalwearsthevariantthatitisgiven", 40),
            // F1.4d A9c: the creative samples of every variant. The dev SSD runs take 10 ticks.
            machineTest("anallvarianttubeissequencedontothedrive", 100),
            machineTest("anallvarianttubestartsitsownrun", 60),
            machineTest("thefishtubeisolatesthecolourgene", 60),
            machineTest("thetesttubetabhasoneallvarianttubepervariantanimal", 20),
            machineTest("thesyringetabhasonesyringepervariantandhorsecoat", 20),
            machineTest("thesyringetabhasonlydinosaursanddonors", 20),
            machineTest("agoldconduitjoinsacoppernetwork", 20),
            machineTest("agoldconduitswapsaplacedcopperoneandgivesitback", 20),
            machineTest("acopperconduitdoesnotswapagoldone", 20),
            machineTest("aswappedconduitkeepsthenetworkpowered", 20),
            machineTest("eachendpointhasthelossofitsline", 20),
            machineTest("aswappedconduitchangesthelossatthenexttick", 20),
            machineTest("anemptygeneratorisnostartandachargedoneis", 20),
            machineTest("twonetworksthatjoinkeeptheirlosses", 20),
            machineTest("acutlinegivesthefarpartitsownloss", 20),
            machineTest("anewcellofamachinebesideanearerconduitlowersitsloss", 20),
            machineTest("aquietnetworkcomputesnopaths", 140),
            machineTest("athousandconduitnetworkcomputesitspathsonce", 20),
            new TestEntry("achangedlosskeycomputesthepathsagain", HerdGameTests.ARENA, 60,
                    environment("achangedlosskeycomputesthepathsagain"), true),
            machineTest("withtheneargeneratorawaythefargeneratorslinecounts", 1200),
            machineTest("thefarconsumerspayfortheirlineandthenearonedoesnot", 40),
            machineTest("abranchdoesnotcostthenearconsumer", 40),
            machineTest("aswitchedoffneargeneratorwithanemptybuffergivesnofreeline", 40),
            machineTest("aneargeneratorthatrunsouthandsthelinetothefarone", 40),
            machineTest("areceiverthattakeslesscostsless", 40),
            machineTest("alongcopperlinetripsageneratorthatashortonedoesnot", 40),
            machineTest("agoldlineofthesamelengthdoesnottrip", 40),
            machineTest("arestthatnoreceivercanbepaidfromislostinthattick", 40),
            machineTest("alastfeisdeliveredwhileareceivercanbepaid", 40),
            configuredMachineTest("aloweredlossstartsatrippednetworkagain", 60),
            machineTest("eachpageslotmapstoitsmachineslot", 20),
            // F1.5 final review F12: a hatch's stamina, registered by GameTestInit.
            speciesTest("ahatchlingstartswithfullstaminaatitseditedmaximum"),
            // F1.4d A14: new DNA never makes a pick sure, registered by GameTestInit.
            speciesTest("astoredpickturnssureonlybyaclickateightypercent"),
            speciesTest("astoredpickstaysunsureateightypercentwhiletwogeneeditsfilltheslots"),
            // F1.4d A3: the saved forms of the Power Conduit, registered by PowerTestInit.
            machineTest("anoldconduitblockidgivesthecable", 20),
            machineTest("anoldconduititemstackloadsasthecable", 20),
            machineTest("anoldconduitblockstateloadswithitsarms", 20),
            machineTest("anoldconduitblockentityloadsonthecable", 20),
            machineTest("afargeneratorrestartsatrippedline", 40),
            machineTest("replacingaconduitkeepsanoverloadedlinetripped", 40),
            // F1.4d A5: the tester commands, registered by GeneTestInit. Each limit is shorter than
            // the run that the command ends.
            machineTest("finishendsaprocessorrun", 40),
            machineTest("finishendsasequencingrun", 40),
            machineTest("finishendsasynthesisrun", 40),
            machineTest("finishsavesarunwithnopower", 20),
            machineTest("finishendsaneggprint", 60),
            machineTest("finishhatchestheegginsight", 20),
            machineTest("finishmakesanincubatedeggatonce", 40),
            machineTest("finishonaprocessorpartfindsitsmaster", 40),
            machineTest("finishonaneggprinterpartfindsitscore", 60),
            machineTest("finishonanincubatorpartfindsitscore", 20),
            machineTest("finishchangesnothingonanidlemachine", 40),
            machineTest("thedriveopenseveryedit", 20),
            // The horn picks of the Triceratops (F1.5b Task 6), registered by GeneTestInit.
            machineTest("thehatchedtriceratopshasthepickedhorns", 20),
            // The tint that a donor gives by itself (F1.5b Task 9, D878), registered by
            // GeneTestInit.
            machineTest("ahalfdonorshiftsmorethanatenthandaplayercolourstays", 20),
            // The base and the genome at Begin, registered by GeneTestInit.
            machineTest("begingivesanuntouchedsequenceritsfirstdinosaur", 100),
            machineTest("beginrefusesagenomewithnodinosaurbase", 100),
            machineTest("abasepicktakestheselectiononlywhilethegenomehasnone", 100),
            machineTest("beginprintsthegenomeofthedriveintheslot", 100),
            machineTest("beginkeepsavalidlayerpick", 100),
            // The named variants and the variant of the biome on the server (F1.5b Task 24),
            // registered by GeneTestInit. A test that hatches, changes the server file or loads
            // the species records again runs alone.
            machineTest("athreegenevariantapplieswithnofreeeditslot", 20),
            machineTest("agenethatisnotisolatedisrefused", 20),
            machineTest("adriveat99percentisrefused", 20),
            speciesTest("anamedvariantwishofanoldversionisrefused"),
            machineTest("aforgededitofalockedgeneisrefused", 20),
            machineTest("askinthatthespecieslacksisrefused", 20),
            machineTest("apickwithahealtheditinonewishpasses", 20),
            machineTest("athousandhatchesneverpickanamedvariant", 20),
            machineTest("ayoungdoesnotinheritthename", 20),
            speciesTest("anamedvariantgeneshowsontheeggandtheanimal"),
            configuredMachineTest("therowthepreviewandthetubehaveonevariant", 200),
            machineTest("adriveswapdropsthepickatsynthesis", 100),
            machineTest("anuntouchedsequencerprintsthebiomevariant", 100),
            machineTest("thepartsgooninanyorderafterthebase", 400),
            machineTest("apartwithnobaseisnotplaced", 400),
            machineTest("anunfinishedprinteropensnoscreenandtakesnothingfromahopper", 400),
            machineTest("thecreativepairplacesafullprinter", 400),
            machineTest("asurvivalbreakdropsslotsupgradesgaugeandallfourpartsonce", 400),
            machineTest("achipandasensorgoinbyhandandbyslot", 400),
            machineTest("thesensorandthechipsurviveareload", 400),
            machineTest("thesameupgradeagainstaysinthehandandopenstheprocessorscreen", 400),
            machineTest("theprinttimesareteneightsixandfourminutes", 400),
            machineTest("thedevchipprintsintenticksononebuffer", 400),
            machineTest("aprintmakestheeggofthesyringeandgivestheemptysyringeback", 400),
            machineTest("thegaugetakesbonemealatonceandastackprintsfoureggs", 400),
            machineTest("aforcedfailuregivesacrackedeggandthesyringeandkeepsthebonemeal", 1200),
            machineTest("withasensorthesamerollprintstheegg", 400),
            machineTest("afterthequeuedrollsthelevelsrandomdecidesagain", 400),
            machineTest("twohundredrealprintsbreakastheirrollssay", 400),
            machineTest("atthetickaprintendsthestateisdoneorfailedandtheneedleisoff", 400),
            machineTest("takingthesyringeoutsetstheprogresstozero", 400),
            machineTest("anothersyringeinthesameticksetstheprogresstozero", 400),
            machineTest("apickupwiththenextjobreadyletstheplatformriseintenticks", 400),
            machineTest("onesyringemoreofthesamekindkeepstheprogress", 400),
            machineTest("ahopperputsinonlybonemealandtherightsyringe", 400),
            machineTest("theprinterpaysitskeyoneachprintingtick", 400),
            machineTest("withnopowertheprintkeepsitsprogressandtheneedlestops", 400),
            machineTest("thestatefollowsthepowerwithnoslotchange", 400),
            machineTest("eachstateofthetableshowsonarealmachine", 400),
            machineTest("anemptyprinterraisesnofault", 400),
            machineTest("asyringewithnobonemealraisesnoinput", 400),
            machineTest("abrokeneggshowsprintfailedalsowithasyringewaiting", 400),
            machineTest("afailedprintthrowstheshellofitsspecies", 400),
            machineTest("theupdatetagroundtripkeepseveryrenderedfield", 400),
            machineTest("apoweredidleprintershowsitslitidlemodel", 400),
            machineTest("aprinterwithnopowerisdarkandpuffssmoke", 400),
            machineTest("theprinterplaysitspowerdownoneachpowerloss", 400),
            machineTest("apowerchangewhileaneggwaitsstillgetsitsticks", 400),
            machineTest("anidleprintersendsnosync", 400),
            machineTest("aprintingprintersendsnosyncbetweenitsedges", 400),
            machineTest("awaitingeggholdstheposewithnotickwork", 400),
            machineTest("ascreenthatstaysopenasksfornotick", 400),
            machineTest("aslotchangewithnosyringerestartsnothing", 400),
            machineTest("eachprinterstateplaysitsownsoundevent", 400),
            machineTest("areloadedprinterwithawaitingeggplaysnolidsound", 400),
            machineTest("areloadedprintplaysnostartsound", 400),
            machineTest("thelidstatefollowsthescreenandtheegg", 400),
            machineTest("theplatformstaysdownforaneggandforacrackedegg", 400),
            machineTest("atakeneggletstheplatformrisefromwhereitis", 400),
            machineTest("aflipinamovingblendkeepsitsvalue", 400),
            machineTest("anunfinishedprintershowsnoghost", 400),
            machineTest("apausedprintcomesbackpausedafterareload", 400),
            machineTest("apoweredprintgoesonafterareload", 400),
            machineTest("twoclientcopiesgivethesameframesatthirtyand144framespersecond", 400),
            machineTest("adyeonthelidwindowcoloursonlytheglass", 400),
            machineTest("adyeontheshellcoloursonlythebody", 400),
            machineTest("bothcolourssurviveareload", 400),
            machineTest("awetspongeclearstheglassandleavesthebody", 400),
            machineTest("awetspongeclearsthebodyandleavestheglass", 400),
            machineTest("adyeontheopenlidstillcountstheclosedwindow", 400),
            machineTest("adyeneveropenstheprinterscreen", 400),
            machineTest("theprinterscreencloseswhentheprinterisbrokenorfaraway", 400),
            machineTest("themenusendsthegaugethestateandtheuse", 400),
            configuredMachineTest("araisedbonemealcostatthelasttickusesnothing", 40),
            configuredMachineTest("araisedbonemealcostinmidprintkeepstheprogress", 40),
            configuredMachineTest("anidleprinterislitbyitsownbasedraw", 40),
            machineTest("afullhopperunderawaitingeggsendsnosync", 200),
            machineTest("arefusedbegintakesnobase", 100),
            machineTest("adriveat99percentdropsthekeptpickandstoresthehealthedit", 20),
            // The named-variant log line and the debug preset command (F1.5b Task 26). Both
            // change the species records, so each runs alone.
            speciesTest("arangechangelogsthecutgenesonetime"),
            speciesTest("debugpresetchangesnothingandneedslevel2"),
            // The growth clock and the hook of each data load (F2.1), registered by GameTestInit.
            // The quiet test counts 200 ticks; the others end within 10.
            clockTest("timeaddmovestheclockbyitsticksandsendsonepacket", 40),
            clockTest("withnojumpnopacketgoesoutin200ticks", 240),
            clockTest("abackwardtimesetaddsnothing", 40),
            clockTest("thenetherreadstheoverworldclock", 40),
            machineTest("thedataloadhookranfortheserverstart", 20),
            // The fresh bone item (F2.1), registered by GameTestInit.
            fossilTest("afreshboneofatyrannosaurusskullhasitsnameandthesourceremains", 20),
            fossilTest("afreshbonehasnoquality", 20),
            fossilTest("thefreshbonemodelhasacaseforeverypieceofeveryshippedset", 20),
            fossilTest("thefreshboneisinthecreativetab", 20),
            // The smooth growth of the animals (F2.1), registered by GameTestInit. The tests share
            // one environment under an open sky; a test that changes the records, the server file or
            // the day time has one of its own. The limits are the ticks of the steps and some room.
            growthTest("eachsummonedspecieshasthestatsofitsfile", 20),
            growthTest("aspeedgenestillchangesthemovementattribute", 20),
            growthTest("ahatchedvelociraptorstartsatfractionzero", 20),
            growthTest("eachhatchlingboxiseightpercentofitsadultbox", 20),
            growthTest("ahatchlingwithasizefactorofonehalfisstillright", 20),
            growthTest("aninfantvelociraptoristhirtytwopercent", 20),
            growthTest("atyrannosaurusisfullsizeafter45days", 20),
            growthTest("thehitboxgrowswiththemodel", 20),
            growthTest("thelaststepreachestheadultvalues", 20),
            growthTest("anewbornshealthrisesinitsfirstpass", 20),
            growthTest("agrowinganimalsendsnothinginsideonestep", 40),
            growthTest("thesizechangesonlybysteps", 20),
            growthTest("achangedsizegenechangesthebodyatthenextpass", 40),
            growthTest("thegallimimusboxislowerthanitsheight", 20),
            new TestEntry("aspeedgeneofthirtypercentmovesthirtypercentfaster",
                    HerdGameTests.TRACK, 480, environment("aspeedgeneofthirtypercentmovesthirtypercentfaster"), true),
            ownGrowthTest("aspecieswithnowalkspeedkeepsthebaseattribute", 40),
            ownGrowthTest("anightssleepgrowsababyvelociraptor", 20),
            ownGrowthTest("adinosaurthatdrinkseachdaylivespastdaythree", 60),
            new TestEntry("withgrowthofftheanimalkeepsitssizeforatimeshift",
                    HerdGameTests.ARENA, 20, GROWTH_OFF, true, true),
            ownGrowthTest("growsonfromitwhengrowthgoesonagain", 20),
            growthTest("vanillasageholdstheticksuntiladult", 140),
            new TestEntry("withgrowthoffvanillasagestandsstill",
                    HerdGameTests.ARENA, 140, GROWTH_OFF, true, true),
            new TestEntry("afrozenageissavedandloaded",
                    HerdGameTests.ARENA, 20, GROWTH_OFF, true, true),
            new TestEntry("afrozenanimaltakesanewgrowthfraction",
                    HerdGameTests.ARENA, 20, GROWTH_OFF, true, true),
            growthTest("anadultkeepsitsbreedingcooldown", 80),
            growthTest("dominanceriseswiththegrowthfraction", 20),
            growthTest("agoldendandeliondoesnothing", 20),
            ownGrowthTest("ahatchlingeatsanddrinksatonceafterthehatch", 600),
            growthTest("afedyounganimalkeepsitsgrowth", 20),
            growthTest("thefourstageflagsloadfromtheirownkeys", 20),
            growthTest("anidleadultrunsnogrowthstepin1200ticks", 1300),
            ownGrowthTest("areloadrunsonestepperanimalwithin8ticks", 80),
            growthTest("agrowthstepraiseshealthbytheriseofthemaximum", 20),
            ownGrowthTest("areloadthatchangesmaxhealthkeepsthewound", 80),
            ownGrowthTest("neverkillsandneverheals", 20),
            ownGrowthTest("ananimalsavedat30of35loadsat15whenitsrecordfellto20", 20),
            ownGrowthTest("ananimalsavedat30of35loadsat45whenitsrecordroseto50", 20),
            growthTest("asummonwithhealth30andnoattributeskeeps30", 20),
            ownGrowthTest("anestedhealthwrappermovesthewoundonce", 20),
            growthTest("atriceratopsunderalowrooffillstheroomandgrowsinstepswhentheroofgoes", 360),
            growthTest("atriceratopsheldatinfantsizeisfullsizeafter34passes", 400),
            growthTest("underaceilingoneblockhigheritstopsthere", 520),
            growthTest("agallimimusunderathreeblockroofkeepsitsheadfree", 350),
            growthTest("thestandingheightofeachadult", 20),
            growthTest("abrachiosaurusbesideacliffmovesclearandgrows", 20),
            growthTest("abrachiosaurusinapitfillsthepitandstops", 300),
            growthTest("apassengerbesideawallnevergrowsintoit", 140),
            growthTest("aheldsizesurvivessaveandload", 160),
            growthTest("afreedanimalgrowsbackinsmallstepsafteraload", 400),
            growthTest("adeadanimaldoesnotgrowataload", 40),
            growthTest("ananimalthatgetssmallerneverwaits", 20),
            growthTest("ananimalwhosesizemaynotchangekeepsitssizeinfreespace", 80),
            growthTest("aheldanimalsearchesforaplaceonceper100ticks", 540),
            growthTest("apreparedadultbrachiosaurushasitsrealboxbeforeitisintheworld", 20),
            growthTest("abredyounghasitssizebeforeitjoins", 20),
            growthTest("ahatchedyounghasitssizebeforeitjoins", 20),
            growthTest("asummonedanimalandaspawnegghavetheirsizebeforethefirsttick", 20),
            growthTest("aloadedhatchlinghasitssizebeforeitsfirsttick", 20),
            growthTest("anadultbrachiosaurussummonedunderathreeblockroofhasafiniteheight", 20),
            growthTest("growthsendsnogenome", 20),
            growthTest("avelociraptorhatchlingisdrawnfrom48blocks", 20),
            growthTest("alinebesideahatchlingpicksit", 20),
            ownGrowthTest("ananimalthatisawayagesonlywhilegrowthison", 20),
            ownGrowthTest("adeadanimalkeepsitsageuntilitlivesagain", 20),
            growthTest("ayoungtriceratopsnevergrowsintoaboat", 20),
            // What a new growth block of a species file does to a living animal (F2.1), registered
            // by GameTestInit.
            ownGrowthTest("anadultstaysadultwhenitsgrowthtimedoubles", 40),
            ownGrowthTest("ahalfgrownanimalkeepsitsfractionwhenitsgrowthtimedoubles", 40),
            ownGrowthTest("ahalfgrownanimalkeepsitsfractionwhenitsgrowthtimehalves", 40),
            ownGrowthTest("afrozenanimalkeepsitsfractionwhenitsgrowthtimedoubles", 40),
            ownGrowthTest("asavewiththeoldgrowthtimeloadswiththesamefraction", 40),
            ownGrowthTest("anoldsavewithnogrowthtimetakesthetimeoftoday", 40),
            ownGrowthTest("anewbaseheightchangestheratioofananimalwhoseheightstays", 40),
            ownGrowthTest("alowerbaseheightnevergrowsaheldanimalintoitsroof", 240),
            ownGrowthTest("aheldanimalloadsbelowitsroofafteralowerbaseheight", 240),
            ownGrowthTest("anoldsavewithnobaseheightkeepsitsheight", 20),
            // The body mass and the knockback (F2.1), registered by GameTestInit.
            growthTest("anadultvelociraptormoveslessthan45percentofitshatchling", 40),
            growthTest("ahatchlingmovesasfarasapig", 40),
            growthTest("anadulttriceratopsbarelymoves", 40),
            growthTest("ablastandawindchargepushbythesameshare", 20),
            growthTest("themassisthesameinbothsizemodes", 20),
            ownGrowthTest("anewclassmasschangesananimalwithnooverridewithin8ticks", 80),
            growthTest("abrachiosaurushatchlinghasalittleresistance", 20),
            // The entity types and the species tracking range (F2.1), registered by GameTestInit.
            machineTest("everydinosaurtypeisacreatureandisallowedonpeaceful", 20),
            machineTest("everydinosaurneedsnoplayerneartostay", 20),
            speciesTest("everyspeciesistrackedfromtenchunks"),
            speciesTest("apackcanchangethetrackedrange"),
            // The mixin audit (F2.1): each loader registers its own function under this id.
            machineTest("everymixinisapplied", 20),
            // The meat of the animals (F2.1), registered by GameTestInit.
            fossilTest("rawmeatsmeltstocookedmeatofthesamespecies", 20),
            fossilTest("rawmeatfeedsthreeandcookedmeateight", 20),
            fossilTest("themeatsareinthethreetagsandthecreativetab", 20),
            // The body rules of a dinosaur (F2.1), registered by GameTestInit.
            growthTest("avelociraptorhatchlingturnsat20andanadultat10", 20),
            growthTest("ahalfturntakesahatchling13ticksandanadult22", 20),
            growthTest("avelociraptorwithagilityplus30finishesa120degreeturninfewerticksthanonewithminus30", 20),
            growthTest("awalkinganimalneverturnsfasterthanitstopturn", 150),
            growthTest("aclientcopyeasesitsbodywiththeserverstopturn", 20),
            new TestEntry("eachspeciesatfiveageswalksthroughberrybushesunhurtandatitsopengroundspeed",
                    HerdGameTests.TRACK, 20, GROWTH, true, true),
            new TestEntry("apigonthesamepathishurtandslower",
                    HerdGameTests.TRACK, 20, GROWTH, true, true),
            growthTest("cactusfireandlavastillhurteachspecies", 20),
            growthTest("afallintoabushstillresetsthefalldistance", 20),
            growthTest("ahatchlingvoicehasvolume0point2andanadult1point0", 20),
            growthTest("ahalfgrownanimalhasavoicebetweenyoungandadult", 20),
            ownGrowthTest("ahatchlingroarisafifthasloudasanadultroar", 200),
            growthTest("ahatchlingstephaspitchtwoandanadultstepone", 20),
            growthTest("isatenthasloud", 20),
            growthTest("thetwelveneedaccessorsaregone", 20),
            growthTest("theneedvaluessaveandloadundertheiroldkeys", 20),
            ownGrowthTest("thestatusbyteschangeonlywhenthestatuschanges", 500),
            ownGrowthTest("ahungryvelociraptorignoresanarmourstandandtakesthepig", 700),
            ownGrowthTest("ahunterthatfallsbelowthepreysthreatgivesup", 400),
            ownGrowthTest("astarvingwoundedhunterhuntson", 400),
            new TestEntry("eachadulthunterrunstoitspreyatitsrunspeed",
                    HerdGameTests.TRACK, 300, environment("eachadulthunterrunstoitspreyatitsrunspeed"), true, true),
            new TestEntry("atyrannosaurusofeighttenthsgrownrunsslower",
                    HerdGameTests.TRACK, 120, environment("atyrannosaurusofeighttenthsgrownrunsslower"), true, true),
            new TestEntry("avelociraptorwithafastgenerunsfaster",
                    HerdGameTests.TRACK, 120, environment("avelociraptorwithafastgenerunsfaster"), true, true),
            ownGrowthTest("aspecieswithnorunspeedrunswiththeoldmodifier", 60),
            ownGrowthTest("afightoftwotyrannosaurusalsorunsattherunmodifier", 60),
            ownGrowthTest("ahunterswalktoitsfeederkeepsthemodifierofitsbehaviour", 300),
            new TestEntry("thebitelandsonpreythatwalksaway",
                    HerdGameTests.TRACK, 1000, environment("thebitelandsonpreythatwalksaway"), true, true),
            growthTest("thebitestartsandstopsthechaseattodaysreach", 20),
            growthTest("aplayerkillofeachadultgivesitsexperience", 20),
            growthTest("akillbyfalldamagewithnoplayerhitgivesnone", 20),
            growthTest("anewborngivesnone", 20),
            ownGrowthTest("arestingdinosaurisneverinvanillassleepingpose", 500),
            growthTest("adeadanimalbecomesacarcassattheendofitsdeathclip", 80),
            dryGrowthTest("adinosaurthatdiedonfireismarkedcooked", 20),
            growthTest("onekilledwithfireaspect", 20),
            growthTest("onekilledwithaplainswordisnot", 20),
            growthTest("asavebetweenafireaspectkillandthecarcasskeepstheflag", 120),
            ownGrowthTest("avelociraptorkilledfiveticksbeforeitsbitedoesnodamage", 600),
            ownGrowthTest("adyinganimalhasnopathandnorunningbehaviourinthenexttick", 300),
            growthTest("adyinganimaldropsapaththatnobehaviourstarted", 60),
            growthTest("adinosaurstickdoesnotpushasleepingvillager", 20),
            ownGrowthTest("arestendsexactlyatthemaximumofthestamina", 700),
            // The prey lists and the clade tags (F2.1), registered by GameTestInit.
            ownGrowthTest("ahungrytyrannosaurushuntsatriceratopsandnotavelociraptor", 200),
            ownGrowthTest("astarvingtyrannosaurushuntsavelociraptor", 300),
            ownGrowthTest("ahungrytyrannosaurusdoesnothuntatyrannosaurus", 300),
            ownGrowthTest("atestpackcladeinneverattacksisneverhuntedalsobyastarvinghunter", 300),
            ownGrowthTest("twoadulttyrannosaurusstillfightovertheirplace", 140),
            ownGrowthTest("atestpackcladekeepsahungrytyrannosaurusoffapigandanabsentmodentryloadswithnoerror", 200),
            ownGrowthTest("apigintwocladetagshasnocladeandlogsonewarning", 200),
            ownGrowthTest("apigthatentersanavoidedcladeduringahuntisdroppedwithin20ticks", 300),
            ownGrowthTest("ahungrytyrannosaurusstillhuntsacowandasurvivalplayer", 300),
            ownGrowthTest("afeederwithonlywheatdoesnotstopahunt", 300),
            ownGrowthTest("afeederwithmeatstillstopsahunt", 300),
            new TestEntry("achasethatcannotsucceedendswhenthestaminaisempty",
                    HerdGameTests.TRACK, 200, environment("achasethatcannotsucceedendswhenthestaminaisempty"), true, true),
            new TestEntry("ahunterthatgaveupstartsnohuntuntilitsrestends",
                    HerdGameTests.TRACK, 500, environment("ahunterthatgaveupstartsnohuntuntilitsrestends"), true, true),
            new TestEntry("astarvinghuntergivesupatthesametickandhuntsagainwhenitisnolongertired",
                    HerdGameTests.TRACK, 600, environment("astarvinghuntergivesupatthesametickandhuntsagainwhenitisnolongertired"), true, true),
            ownGrowthTest("astarvinganimalthatisnottiredstillgetsupatonce", 300),
            ownGrowthTest("thefightoftwotyrannosaurusdoesnotendatanemptybar", 140),
            ownGrowthTest("ahunterwithnowaytoitspreygivesuptensecondsafteritsfirstpath", 1100),
            ownGrowthTest("ahunterthatgetsawaytoitspreyintimehuntson", 1300),
            // Babies follow a parent (F2.1), registered by GameTestInit.
            ownGrowthTest("ababyfollowsitsparentandstopsthreeblocksaway", 400),
            new TestEntry("ahatchlingdoesnotloseaparentthatwalksfaster",
                    HerdGameTests.TRACK, 600, environment("ahatchlingdoesnotloseaparentthatwalksfaster"), true, true),
            ownGrowthTest("ahungrycalfleavesitsstandingparentforafeeder", 900),
            ownGrowthTest("ahungrycalfleavesitsstandingparentforacarcass", 900),
            new TestEntry("acalfintheherdofitsparentdoesnotfollowbyitself",
                    HerdGameTests.TRACK, 240, environment("acalfintheherdofitsparentdoesnotfollowbyitself"), true, true),
            ownGrowthTest("acalfwithnowaytoitsparenttriesonlynowandthen", 320),
            new TestEntry("ababystopsfollowingbeyondsixteenblocks",
                    HerdGameTests.TRACK, 240, environment("ababystopsfollowingbeyondsixteenblocks"), true, true),
            ownGrowthTest("ababydoesnotfollowaparenttenblocksabove", 240),
            new TestEntry("abrachiosauruscalfstopsbesideitsparent",
                    HerdGameTests.TRACK, 1150, environment("abrachiosauruscalfstopsbesideitsparent"), true, true),
            new TestEntry("thesamewithscalemodeoff",
                    HerdGameTests.TRACK, 1150, environment("thesamewithscalemodeoff"), true, true),
            ownGrowthTest("acalfbelowitsparentonastairstopsbesideit", 500),
            ownGrowthTest("acalfdoesnotwalkintoaparentthatwentupsixblocks", 320),
            ownGrowthTest("twocalvesofoneparentpart", 750),
            growthTest("ayoungcarnivoregetsnohuntingmemory", 20),
            ownGrowthTest("ahungryherbivoredoesnotroamonahunt", 500),
            ownGrowthTest("ahatchlinggetshungryasfastasanadult", 660),
            ownGrowthTest("ahungryyoungcarnivorebesideapigdoesnotattackitandeatsfromameatfeeder", 660),
            ownGrowthTest("ahungryyoungcarnivoreeatsfromacarcass", 900),
            ownGrowthTest("anadulttyrannosaurusoffthelinewalkstothewateranddrinks", 900),
            ownGrowthTest("agallimimusstaysontheedgeabovedeepwater", 900),
            ownGrowthTest("athirstyanimalwithnowaytoitswatertriesonlynowandthen", 900),
            growthTest("arestingcarcasshasnospeedandfallswhenitsblockgoes", 60),
            ownGrowthTest("ahungryvelociraptoreatsacarcassbeforeithuntsapig", 500),
            ownGrowthTest("avelociraptoreatsafreecarcasswhentheneareronesarefencedin", 1200),
            ownGrowthTest("astarvingtiredvelociraptoreatsfirstandliesdownafter", 700),
            ownGrowthTest("avelociraptoreatsnocarcassthroughawallorafence", 500),
            ownGrowthTest("avelociraptorwalksroundawalltoacarcass", 500),
            ownGrowthTest("fortyvelociraptorsdonotlookforacarcassinonetick", 100),
            ownGrowthTest("atiredhungryswimmergoestothebankbeforeacarcass", 800),
            ownGrowthTest("amealendswhenthediethasnomeatanymore", 250),
            ownGrowthTest("atyrannosauruseatsatanopenfeederontwosides", 900),
            ownGrowthTest("atriceratopseatsatanopenfeederontwosides", 900),
            ownGrowthTest("abrachiosauruseatsatanopenfeederontwosides", 900),
            ownGrowthTest("atriceratopseatsanitemafterastraightwalk", 300),
            growthTest("abrachiosaurusdoesnotgoupabankwithabeamcloseoveritsback", 600),
            growthTest("atriceratopshatchlingdoesnotstepontoasunkfence", 500),
            ownGrowthTest("younganimalsdrinkafterastraightwalk", 900),
            growthTest("ayounganimalwithnofoodstarvesasanadultdoes", 20),
            growthTest("aplacedeggisdrawnfrom48blocks", 20),
            growthTest("asummonedparentgetsayoungofitsowntype", 20),
            // A lab hatchling has a home (F2.1), registered by GameTestInit.
            ownGrowthTest("alabhatchlingwithnoadultstayswithineightblocksofitshatchpoint", 660),
            ownGrowthTest("alabhatchlingeatsinsideitshomewhenanearerfeederisoutside", 900),
            ownGrowthTest("alabhatchlingdrinksinsideitshomewhennearerwaterisoutside", 900),
            ownGrowthTest("aroutethatleavestheeightblocksstopsattheedge", 660),
            new TestEntry("alabhatchlingbesideaherdofyoungjoinsnogroupanddoesnotfollowit",
                    HerdGameTests.TRACK, 460, environment("alabhatchlingbesideaherdofyoungjoinsnogroupanddoesnotfollowit"), true, true),
            ownGrowthTest("alabhatchlingcountsasalonefromitsfirsttickandafteraload", 20),
            ownGrowthTest("alabhatchlingwithanadultofitsspeciesnearwalkstothefeeder", 900),
            ownGrowthTest("alabhatchlingpasttheyoungbandisfreeandnotalone", 900),
            ownGrowthTest("alabhatchlingpushedtwelveblocksoutwalksbackinside", 460),
            ownGrowthTest("alabhatchlingbehindawallwalksroundittoitshome", 900),
            ownGrowthTest("athirstylabhatchlingbehindawallwalksroundittothewater", 900),
            ownGrowthTest("thefirstpassofalabhatchlingkeepsitsadult", 160),
            // The young of a herd (F2.2), registered by GameTestInit.
            trackTest("ayoungoffortypercenthasnoslotandfollowsanadultoftheherd", 1300),
            ownGrowthTest("itdoesnotcountforthecapacity", 40),
            ownGrowthTest("whenitgrowspasthalfitjoinstheherdofitsadult", 200),
            ownGrowthTest("ababybelowaquarterstillfollowsitsparentasbefore", 400),
            trackTest("ayoungchangestoitsparentwhenthatisinreach", 300),
            ownGrowthTest("alabhatchlingfollowsthenearestadultofitsspecies", 400),
            ownGrowthTest("ayoungtakesnoadultbehindawallorfiveblocksabove", 340),
            trackTest("ayoungtwentyblocksbehindisstillayoungoftheherd", 300),
            trackTest("ayoungleavesitsherdwithitsadult", 240),
            ownGrowthTest("amemberthatfallstohalfleavestheherdandfollowsanadult", 200),
            growthTest("alabhatchlinginanotherdimensionisnotalone", 80),
            growthTest("thehatchpointsurvivessaveandload", 20),
            // The carcass of a dead dinosaur (F2.1), registered by GameTestInit.
            growthTest("akilledtriceratopsleavesonecarcassafteritsdeathclip", 200),
            growthTest("acarcassgoesafter24000ticks", 40),
            growthTest("thecarcassispickable", 20),
            growthTest("anewborncarcassisdrawnfrom48blocks", 20),
            growthTest("ausetakesonestageandasecondusewithintentickstakesnone", 40),
            growthTest("ausedropsoneortworawmeatofthespecies", 20),
            growthTest("ausewithlootingthreedropsfourorfive", 20),
            growthTest("anadventureplayergetsnothingandthecarcasskeepsitspool", 20),
            growthTest("asurvivalplayerwithanemptyhandharvests", 20),
            growthTest("anoffhandusedoesnothing", 20),
            growthTest("apacktablecanaskforthetool", 20),
            dryGrowthTest("thecarcassofananimalthatdiedonfiregivescookedmeat", 200),
            growthTest("ofonekilledwithfireaspecttoo", 200),
            dryGrowthTest("acarcasssetonfiregivescookedmeatfromthenon", 40),
            growthTest(
                    "thelaststageofatyrannosaurusdropsfreshbonesofitssetonestackpertickthengoes", 200),
            growthTest("asaveafterthefirstboneloadswiththesamelistanddropstherest", 200),
            growthTest("acarcassofahalfgrownanimalleavesmeatandnobones", 20),
            growthTest("anewborncarcasshasonestageandthengoes", 20),
            ownGrowthTest("withaminimumgrowthofzeroanewborncarcassleavesbones", 200),
            growthTest("akilledvelociraptordropsnoteeth", 300),
            ownGrowthTest("abiteshrinksthepoolbyoneshareandfeedsthebiter", 120),
            ownGrowthTest("ahungryvelociraptorwalkstoacarcassandeats", 400),
            ownGrowthTest(
                    "alonehatchlingeatsthecarcassinsideitshomeandnottheneareroneoutside", 500),
            ownGrowthTest("ahungrytriceratopsignoresit", 140),
            dryGrowthTest("acarcasssurvivessaveandload", 200),
            growthTest("adarkenedcarcasshasdarkerlayercolours", 20),
            growthTest("nobloworblastusesupacarcass", 60),
            dryGrowthTest("aburningcarcasslosesnomeat", 140),
            growthTest("akilledcarcassgoeswithnodrops", 20),
            ownGrowthTest("acarcasshastheageandthetimeofthedeath", 300),
            // The Debug Stick and the operator commands spawn, watch and preset (F2.1), registered by GameTestInit.
            growthTest("thestickshowsneedandactivitytoitsholderonly", 20),
            growthTest("asurvivalplayerwithnopermissiongetsnothing", 20),
            growthTest("athirstyrestinganimalshowsthirstandrest", 100),
            growthTest("spawnmakesoneadultwiththegenesofthetag", 40),
            new TestEntry("spawnwithgrowthoffisstillanadult",
                    HerdGameTests.ARENA, 40, GROWTH_OFF, true, true),
            growthTest("eachbadtaggivesnoentityandnamesitsfield", 20),
            growthTest("spawnunderalowroofgivesanerrorandnoentity", 20),
            growthTest("spawnunderaroofofthirteenblocksstands", 20),
            growthTest("atyrannosauruswithasizegeneofplus20needsitsrealheight", 20),
            ownGrowthTest("presetreadsthewatchedanimalfirst", 20),
            ownGrowthTest("andtheanimalinsightwithnowatch", 20),
            growthTest("watchclearandtheremovaloftheanimalendthewatch", 20),
            // The attack target of the animals (F2.1), registered by GameTestInit.
            ownGrowthTest("ahungryvelociraptorhuntsapig", 400),
            ownGrowthTest("ahungrydilophosaurushuntsapig", 400),
            ownGrowthTest("ahungryherbivorenexttoapiggetsnoattacktarget", 240),
            ownGrowthTest("ayoungofeachspecieshitbyasurvivalplayernevertargetstheplayer", 240),
            ownGrowthTest("ahungryyoungcarnivorenexttoaplayergetsnoattacktarget", 700),
            growthTest("everyvanillalivingtypehasitspreykind", 20),
            growthTest("novanillaanimalistoostrongforavelociraptor", 20),
            ownGrowthTest("aplayerinfulldiamondarmourwithadiamondswordistoostrongforavelociraptorthatdoesnotstarve", 20),
            ownGrowthTest("aplayerinfulldiamondarmourwithadiamondswordishuntedbyastarvingone", 200),
            growthTest("anirongolemisneverhuntedbyatyrannosaurus", 20),
            ownGrowthTest("ahungryvelociraptorhuntsacow", 400),
            ownGrowthTest("ahungryvelociraptorhuntsasheep", 400),
            ownGrowthTest("ahungryvelociraptorhuntsarabbit", 400),
            ownGrowthTest("ahungryvelociraptorhuntsavillager", 400),
            ownGrowthTest("ahungrydilophosaurushuntsachicken", 400),
            ownGrowthTest("ahungrydilophosaurushuntsagoat", 400),
            ownGrowthTest("ahungrydilophosaurushuntsavillager", 400),
            ownGrowthTest("ahungrytyrannosaurushuntsahorse", 400),
            clockTest("ahungryvelociraptornexttoazombieasnowgolemandanarmourstandgetsnoattacktarget", 400),
            ownGrowthTest("ahungryadultvelociraptordoesnothuntavelociraptoralsowhenitstarves", 700),
            ownGrowthTest("astarvingtyrannosaurushuntsanothertyrannosaurusandnotitsfamily", 200),
            ownGrowthTest("ahungrysummonedtyrannosaurushuntsasummonedtriceratops", 200),
            ownGrowthTest("ahungryhatchedvelociraptordoesnothuntasummonedvelociraptor", 400),
            new TestEntry("abitelandsonatargetthatmovesawayatsprintspeed",
                    HerdGameTests.TRACK, 450, environment("abitelandsonatargetthatmovesawayatsprintspeed"), true, true),
            new TestEntry("avelociraptorcatchesarunnerwithaleadofsixblocks", HerdGameTests.TRACK, 200,
                    environment("avelociraptorcatchesarunnerwithaleadofsixblocks"), true, true),
            ownGrowthTest("astartedbitelandsonatargethalfablockbeyonditsreach", 200),
            ownGrowthTest("astartedbitemissesatargettwoblocksbeyonditsreach", 200),
            ownGrowthTest("abitestilltakestwentyticks", 200),
            growthTest("ahunterasksforthefencelast", 20),
            ownGrowthTest("ahunterjudgeseachscanonce", 200),
            growthTest("apostbetweenhunterandpreyisseenateachdistance", 20),
            ownGrowthTest("ahunterthatlosesitspreyatafenceendsitsattackpose", 900),
            ownGrowthTest("ahuntthatdoesnotstartleavesnowishtobreakafence", 900),
            // The one test for an attack target (F2.1), registered by GameTestInit.
            growthTest("atargetcountsbelow35blocksfromfeettofeet", 20),
            growthTest("atargetinanotherworlddoesnotcount", 20),
            growthTest("adeadaremovedandacreativetargetdonotcount", 20),
            trackTest("avelociraptorkeepsatarget1blockinsideitsrangeanddropsit1blockoutside", 200),
            trackTest("avelociraptordropsatargetthatdies", 200),
            trackTest("avelociraptordropsatargetthatleavestheworld", 200),
            trackTest("avelociraptordropsaplayerwhogoestocreative", 200),
            trackTest("preythatrunsoutoftherangeisletgo", 200),
            trackTest("therangeholdsforafighttoo", 200),
            trackTest("ahungryvelociraptorleavesacreativeplayeralone", 200),
            trackTest("ahuntstartsat34blocksandnotat36", 200),
            trackTest("aspeciesrulethatallowseverythingkeepsnolosttarget", 200),
            trackTest("onpeacefulahuntergoesafteraplayerasonnormal", 450),
            // The path search on land and the drop limits (F2.1), registered by GameTestInit.
            growthTest("atriceratopshatchlingwalksontoabottomslabandupaoneblockrise", 400),
            growthTest("atriceratopshatchlingfindsnopathupablockwithacarpetortwosnowlayers", 400),
            growthTest("anadultbrachiosaurusreachesfoodonatwoandahalfblockbank", 400),
            growthTest("ananimalwithastepoftwoandahalfreachesatwoandahalfblockbank", 400),
            growthTest("ananimalwithastepoftwoandahalfdoesnotreachfoodonathreeblockbank", 400),
            growthTest("acolumnunderanoverhanggivesnorise", 400),
            growthTest("atyrannosaurusfindsnopathoveraoneblockrisetoppedbyanoakfence", 400),
            growthTest("astepontoablockwithagapisnottaken", 400),
            growthTest("anoakfenceastonewallaclosedgateandanelectricpostarefencelikeandstoneisnot", 20),
            growthTest("anadulttyrannosaurusdoesnotpaththroughaonewidegap", 700),
            ownGrowthTest("anadultbrachiosaurusreachesafeederinaonewidealcove", 600),
            ownGrowthTest("avelociraptordoesnoteatthroughawallorafence", 900),
            ownGrowthTest("abrachiosaurusdoesnoteatthroughawallorafence", 900),
            growthTest("theeatingreachfollowsthecolumnsofthebody", 20),
            ownGrowthTest("ahunterstaysontheedgewhileitspreyrunsalongit", 640),
            new TestEntry("ahuntercatchespreythatfleesataslant", HerdGameTests.TRACK, 900,
                    environment("ahuntercatchespreythatfleesataslant"), true, true),
            ownGrowthTest("nospeciescirclesaplaceofitspathroundtheendofawall", 3300),
            growthTest("avelociraptorhatchlingwalksthroughanopendoorwithnooverlapwiththepanel", 400),
            growthTest("avelociraptordoesnotcatchonthedoorpanel", 400),
            growthTest("adoorthatclosestwoblocksaheaddropstheaim", 400),
            growthTest("acloseddoorgivesnopath", 400),
            ownGrowthTest("ahuntergoesdownasixblockedge", 640),
            ownGrowthTest("ahunterstaysonasevenblockedge", 640),
            ownGrowthTest("ahunterrunsroundlava", 900),
            ownGrowthTest("ahunterrunsroundfire", 900),
            ownGrowthTest("ahunterturnsawayfromflowinglava", 900),
            ownGrowthTest("ahunterthrownoffitswayrunsroundthecornerofafire", 900),
            new TestEntry("ahunterdoesnotrunbackbeforepreyonastep", HerdGameTests.TRACK, 900,
                    environment("ahunterdoesnotrunbackbeforepreyonastep"), true, true),
            ownGrowthTest("ahunterclimbsawindingstairtoitsprey", 400),
            growthTest("astraightrunendsbeforeeachblockthatapathgoesround", 20),
            ownGrowthTest("ananimalthatanotherholdsbackeatsinreach", 400),
            ownGrowthTest("acalmanimalstaysonafourblockedge", 240),
            ownGrowthTest("acalmanimalgoesdownthreeblocksunhurt", 240),
            growthTest("thedroplimitfollowsthehealthofthehunter", 20),
            growthTest("awoundedhunterplansnopathoverafourblockedge", 20),
            // The own ground speed of each species (F2.1), registered by GameTestInit.
            new TestEntry("eachadultwalksatitsownspeed", HerdGameTests.TRACK, 760,
                    environment("eachadultwalksatitsownspeed"), true, true),
            new TestEntry("agrazingbrachiosauruswalksatitsfloororstands", HerdGameTests.TRACK, 440,
                    environment("agrazingbrachiosauruswalksatitsfloororstands"), true, true),
            new TestEntry("apathwalkofaslowanimalgetsitsfloor", HerdGameTests.TRACK, 80,
                    environment("apathwalkofaslowanimalgetsitsfloor"), true, true),
            growthTest("astoponapathisnotliftedtothefloor", 20),
            new TestEntry("aslowwaitingleadermovesatitsfloor", HerdGameTests.TRACK, 800,
                    environment("aslowwaitingleadermovesatitsfloor"), true, true),
            new TestEntry("aslowfolloweronafallbackpathmovesatitsfloor", HerdGameTests.TRACK, 300,
                    environment("aslowfolloweronafallbackpathmovesatitsfloor"), true, true),
            new TestEntry("abrachiosaurusonalongwalkisnevercalledstuck", HerdGameTests.TRACK, 700,
                    environment("abrachiosaurusonalongwalkisnevercalledstuck"), true, true),
            new TestEntry("aherdofthreetriceratopskeepsitsformationonajourneyof40blocks", HerdGameTests.TRACK, 2300,
                    environment("aherdofthreetriceratopskeepsitsformationonajourneyof40blocks"), true, true),
            // The push by weight (F2.1), registered by GameTestInit.
            growthTest("onepushgivesachicken0point05andthetriceratopsnothing", 20),
            growthTest("onepushgivestwooverlappedgallimimusvanillasvalue", 20),
            growthTest("azombiemovesanadultvelociraptorlessthanathirdasfarasitismoved", 20),
            growthTest("tenchickensagainstanadulttriceratopsmoveitlessthan0point05blocksin100ticks", 120),
            growthTest("twoadultgallimimusthatoverlappart", 120),
            growthTest("ahatchlingamongadultsmovesanddoesnotmovethem", 60),
            growthTest("ahatchlinginitseggisnotpushed", 80),
            growthTest("aplacedeggisstillpushed", 20),
            growthTest("aboatthathitsatriceratopsisstoppedasbyacow", 20),
            // Water on the animal (F2.1), registered by GameTestInit.
            growthTest(
                    "anadulttriceratopswalksthroughaonedeepriveratninetenthsofitslandspeed", 200),
            growthTest("atriceratopshatchlingswimsinitwithnobobbing", 250),
            growthTest("fromrestthefeetneverriseabovetheline", 150),
            growthTest("aswimmermovesonceatick", 200),
            ownGrowthTest("agallimimuswithwaterline0point35settlesat0point35ofitsheight", 150),
            growthTest("agallimimusonaraggedbankchangesmodeexactlytwice", 310),
            growthTest("aswimmingvelociraptorstepsupaledgeunderthesurface", 400),
            growthTest("asmallswimmerdoesnotstepoutontothebank", 150),
            growthTest("aswimmerwithitsfeetonthegrounddoesnothopatthebank", 150),
            growthTest("aswimmerfarunderthesurfacestepsupaledge", 60),
            growthTest("thecurrentdoesnotpushawader", 100),
            growthTest("thewadingspeedgoesattheendofthewade", 60),
            growthTest("aswimmerwithajumpinputineachtickstaysatitsline", 160),
            growthTest("aswimmerloadedbetweenitsdepthsstillswimsandagroundedonewades", 100),
            growthTest("aloadedswimmerhasitsswimflagbeforeitsfirsttick", 60),
            growthTest("aloadedswimmerwhosewaterisgonehasnoswimflagafteritsfirsttick", 60),
            growthTest("ahatchlingwithnoheightrunsvanillawatermovementforonetickthenswims", 100),
            growthTest("apushof0point4returnstothelinewithin60ticksandneverbelowit", 160),
            growthTest("astoneblockabovetheswimmerstopsitwithnoupwardmotionafterthefirsttick", 160),
            growthTest("ahatchlingtwentyblocksunderthesurfacerisestoitsline", 160),
            growthTest("anadultbrachiosauruswadesinsixdeepwaterwithitseyesdry", 160),
            growthTest("aswimmerwhosepondisdrainedfallsandwalks", 255),
            ownGrowthTest("athirstyanimalinwaterdrinkswhereitstands", 600),
            growthTest("theswimflagiswrittenoncepermodechange", 140),
            growthTest("onehundredswimmersprobeatmostnineblockseachpertick", 100),
            growthTest("aprobeofanunloadedcolumnloadsnochunk", 20),
            growthTest("atriceratopswadesthroughapondfulloflilypads", 300),
            growthTest("abrachiosaurusdoesnotclimbonlilypads", 160),
            growthTest("abrachiosaurusinsixdeepwaterbreaksthelilypadsoveritsback", 500),
            growthTest("atyrannosaurusswimsatitslineunderlilypads", 220),
            growthTest("astoneslaboverthewaterisstillaroof", 160),
            ownGrowthTest("withmobgriefingoffeverylilypadstays", 300),
            growthTest("avelociraptorinaboatkeepsthemodeland", 100),
            ownGrowthTest("anadulttyrannosaurusswimstoaplayerinastillboat", 300),
            growthTest("aswimmingtyrannosauruspassesanemptyboat", 200),
            growthTest("awadingtyrannosauruspassesanemptyboat", 200),
            growthTest("achestboatandaraftdriftasidetoo", 200),
            growthTest("aboatwithapigisswumthroughandstays", 250),
            growthTest("aboatwithaplayerisswumthroughandstays", 250),
            growthTest("aswimmingdilophosaurusisstoppedbyafullboat", 200),
            growthTest("atyrannosaurusonlanddoesnotgothroughaboat", 200),
            growthTest("aboatstillstopsavelociraptorandatyrannosaurusonland", 200),
            growthTest("aboatatthebankdoesnotstoptheclimbout", 100),
            growthTest("thesixadultsfloatwithdryeyesinbothsizemodes", 560),
            growthTest("theeyesareatoneheightinbothsizemodes", 20),
            growthTest("abrachiosaurusunderalakewalksasonland", 160),
            growthTest("abrachiosaurusunderalavalakewalksasonland", 160),
            // The climb-out (F2.1), registered by GameTestInit.
            growthTest("ababytyrannosauruswalksroundathreedeeppond", 900),
            growthTest("anadulttriceratopscrossesaonedeepriveranddoesnottakethethirtyblockdetour", 600),
            ownGrowthTest("onecrossingbeatsthesandbarroutethatisfourcheaperwithnotoll", 600),
            ownGrowthTest("withatollofzerotheislandroutewins", 600),
            ownGrowthTest("areloadthatmakesdeepwatercostlymovestheroutetoland", 1600),
            ownGrowthTest("onehundredidleanimalsrebuildnopricesin1200ticksandatmostonehundredafterareload", 1400),
            ownGrowthTest("ahungryanimalretriesonceandreachesthespotbesideitsfeeder", 900),
            ownGrowthTest("athirstyanimalretriesonthewaytoitswater", 900),
            ownGrowthTest("ahunterretriesonthewaytoitsprey", 900),
            growthTest("aretrythatdoesnotreachthegoalkeepsthefirstresult", 600),
            ownGrowthTest("awanderwalkandaherdwalkdonotretry", 900),
            growthTest("aswimmingtriceratopsgoesroundabridgeoneabovethewaterandunderonefiveabove", 2800),
            new TestEntry("astreamhalfwaydoesnotshortenthewalk",
                    HerdGameTests.TRACK, 858, environment("astreamhalfwaydoesnotshortenthewalk"), true, true),
            growthTest("aswimmerfindsapaththroughapondfulloflilypads", 900),
            ownGrowthTest("aherdmemberwadesthroughlilypadsandisnotstopped", 600),
            ownGrowthTest("withmobgriefingoffthepathgoesoverthelilypads", 600),
            ownGrowthTest("ahuntertargetspreyintheshallowsandnotpreyunderwater", 500),
            ownGrowthTest("apathwaitswhileitsanimalclimbsoutofthewater", 600),
            ownGrowthTest("agallimimusandatyrannosauruskeeptheirpathonalongswimatrunspeed", 900),
            ownGrowthTest("avelociraptorkeepsitspathonalongswimatwalkspeed", 1200),
            ownGrowthTest("aswimmerbeforeawallthatitspathdoesnotknowisstuck", 900),
            ownGrowthTest("aherdmemberfindsitswayoutofdeepwater", 900),
            ownGrowthTest("acalfthatfollowsitsparentpaysthewaterpriceandthetoll", 1200),
            ownGrowthTest("afollowrunleavesthewaterpriceofacalfasitis", 300),
            growthTest("awadeplaceandashorehavethetypeoftherule", 100),
            ownGrowthTest("afterasecondsearchthatfailsthenextoneforthegoalwaits40ticks", 300),
            ownGrowthTest("ablockchangeduringtheclimbdoesnottakethepathaway", 600),
            growthTest("anadulttyrannosaurusswimsoverabottomofthreeandfourblocks", 1200),
            growthTest("aherdwalktothegoalofaneedwalkthatendeddoesnotretry", 200),
            growthTest("agallimimusgetsontoashelfonedeepfromwaterthreedeep", 900),
            growthTest("adilophosaurusgetsontoashelfonedeepfromwaterthreedeep", 900),
            growthTest("atyrannosaurusgetsontoashelfonedeepfromwaterthreedeep", 900),
            growthTest("atyrannosaurusgetsontoashelftwodeepfromwaterfourdeep", 900),
            growthTest("atyrannosaurusstepsontoashelftwodeepfromwaterthreedeep", 900),
            growthTest("agallimimusgetsontoashelfunderalowbridge", 900),
            ownGrowthTest("noswimmerleavesapenwithafencewithnopower", 700),
            ownGrowthTest("noswimmerleavesapenwithafencewithpower", 700),
            ownGrowthTest("aswimmergoesthroughanopengateinafenceandnotthroughaclosedone", 900),
            ownGrowthTest("aswimmergoesthroughanopendoorinafenceandnotthroughaclosedone", 900),
            ownGrowthTest("noswimmerpassesalowsecurityfenceatthebank", 700),
            ownGrowthTest("noswimmerpassesahighsecurityfenceatthebank", 700),
            ownGrowthTest("bothswimmersleavethroughagapinthefenceatthebank", 1200),
            ownGrowthTest("aswimmerinthecellofthewireplansnowaythroughit", 400),
            ownGrowthTest("anadulttyrannosaurusinathreedeeppondclimbsoutwithin600ticks", 600),
            ownGrowthTest("anadulttyrannosaurusinafourdeeppondclimbsoutwithalongrise", 600),
            ownGrowthTest("itstandsonthebankwithintenticksofthekickandneveroverlapsit", 400),
            ownGrowthTest("abanktwoblocksabovethewaterblockisnotclimbed", 400),
            ownGrowthTest("astoneblockovertheledgegivesnokickandnooperation", 700),
            ownGrowthTest("apondwithnoledgestopsthesearchafter600ticks", 900),
            ownGrowthTest("onesearchrunsatmostsixpathtests", 100),
            ownGrowthTest("alilypadisnoledge", 100),
            ownGrowthTest("asaveduringaclimbloadswithnooperation", 400),
            ownGrowthTest("aherdmemberbrachiosaurusgoesupatwoblockbank", 400),
            ownGrowthTest("ahunterclimbsoutafterpreyonthebank", 400),
            ownGrowthTest("ananimalwithapathoverthebankclimbsoutwithoutthesearch", 500),
            ownGrowthTest("atyrannosauruscrossesariverbetweenbanksononepath", 600),
            ownGrowthTest("aherdmemberwithapathoverthebankclimbsout", 500),
            ownGrowthTest("aswimmerbesideahighbankclimbsoutatthelowplace", 600),
            ownGrowthTest("aswimmergoesroundawalltothenearestledge", 1000),
            ownGrowthTest("sixbadledgesdonothideagoodone", 900),
            ownGrowthTest("aledgethatrefusesthekickisnottakenagain", 1500),
            ownGrowthTest("aherdmateontheledgedoesnotkeepaswimmerinthewater", 900),
            ownGrowthTest("aherdtriceratopsonapathalongahighbankclimbsout", 900),
            ownGrowthTest("awalkthatgetsnowhereleadstoanotherledge", 700),
            ownGrowthTest("ledgesthatallfailedaretriedagain", 600),
            ownGrowthTest("aswimmerthatwaitsbesidetheonlyexitgetsthatwayagain", 100),
            ownGrowthTest("aheavyanimalonthenearexitleavestheotherexit", 4000),
            ownGrowthTest("fourtriceratopsclimboutatonelowplace", 5000),
            ownGrowthTest("atyrannosaurusclimbsoutoverarimunderwater", 600),
            // The advancement "Raised to adult" (F2.1), registered by GameTestInit.
            ownGrowthTest("theplayerwhoplacedtheegggetsitwhentheanimalisadult", 40),
            ownGrowthTest("aplayerinanotherdimensiongetsittoo", 40),
            ownGrowthTest("aplayerwhowasawaygetsitwhenheisback", 40),
            ownGrowthTest("aplayerwhojustloggedingetsthetoast", 40),
            ownGrowthTest("thenotegoesafterthegrant", 40),
            ownGrowthTest("anotherplayerneargetsnothing", 40),
            ownGrowthTest("ananimalwithnoplacerhasnonote", 40),
            ownGrowthTest("theeggkeepsitsplacerinasave", 40),
            ownGrowthTest("aneggplacedagainbelongstothelastplacer", 40),
            ownGrowthTest("adeadanimalgivesnothing", 40),
            // The save round trip (F2.1), registered by GameTestInit.
            growthTest("everysavedfieldcomesbackasitwasset", 20),
            growthTest("everyabsentformgivesthedefault", 20),
            growthTest("nosavedkeypathismissingfromthelist", 20),
            growthTest("thesavecontainerismadeonce", 20),
            // The jump of two blocks (F2.1), registered by GameTestInit.
            ownGrowthTest("anadultvelociraptorreachesfoodonatwoblockledgewithnoramp", 900),
            ownGrowthTest("aledgeunderalowroofgivesnolaunch", 600),
            growthTest("theflightfollowstheplanboxeswithinahundredthofablock", 300),
            growthTest("agallimimushatchlingdoesnotjumpatwoblockrise", 400),
            growthTest("atmostonejumppertenticks", 400),
            ownGrowthTest("alongjumpgapintheconfigholdsthenextjump", 600),
            ownGrowthTest("anadultvelociraptorandanadultgallimimusjumpanoakfencetoreachfood", 1800),
            growthTest("agallimimusatsizeratiosevententhsdoesnotjumpanoakfence", 400),
            ownGrowthTest("fouranimalsjumpatonenarrowplaceonunevenground", 900),
            growthTest("areversingvelociraptormakesnojumpuntilthereverseends", 500),
            ownGrowthTest("ajumpthatlandsinwaterendsitsoperationinthattick", 400),
            ownGrowthTest("agallimimusbesideaoneblockmoundstaysinapoweredlowsecuritypaddockforsixthousandticks", 6200),
            ownGrowthTest("agallimimusjumpsoutfromthemoundwiththepoweroff", 1800),
            ownGrowthTest("onlevelgrounditmakesnojumpatalowsecurityfence", 1000),
            ownGrowthTest("powerswitchedonbetweenplanningandlaunchstopsthelaunch", 500),
            trackTest("aherdofgallimimusgoesoveranoakfence", 4000),
            trackTest("aherdofvelociraptorsgoesoveranoakfence", 4000),
            ownGrowthTest("onehundredgallimimusplantheirjumpsoverroughground", 100),
            growthTest("avelociraptorthatstepsdowntoitstakeoffplacejumpsfromthere", 400),
            growthTest("ajumpendswhenthebodyispushedoffitsplan", 400),
            growthTest("ananimalwaitsahundredticksafterajumpthatfailed", 800),
            growthTest("avelociraptormakesnojumpoutofacobweb", 500),
            growthTest("ahuntermakesnojumpdownfourblocks", 400),
            growthTest("ananimalplansapathinthetickafteritsjump", 200),
            growthTest("avelociraptorjumpsontoawallandwalksalongittoitsgoal", 500),
            growthTest("ajumpendsinthetickinwhichthebodyrisesintowater", 200),
            growthTest("ajumpbesidewatergoeson", 200),
            // The swim sprint and the tired swimmer (F2.1), registered by GameTestInit.
            growthTest("ahuntingvelociraptorswimsatonepointfiveafterexactlysixticks", 400),
            growthTest("whenthehuntendsitisbackatonepointzerowithinfourticks", 200),
            ownGrowthTest("aswimmerbrakesinfourticksalsowhentheconfiggoestoonepointzero", 200),
            growthTest("ahatchlingreachesonepointfiveintwoticks", 200),
            growthTest("ahunterbelowathirdofitsstaminakeepsonepointzero", 200),
            growthTest("acalmgallimimushashalfitsstaminaafter1200ticksandacalmvelociraptortoo", 1400),
            growthTest("asprintingswimmerhashalfafter600ticks", 800),
            ownGrowthTest("withashareofzeropointtwofiveacalmswimmerlosesaquarterin1200ticks", 1400),
            ownGrowthTest("withasprintfactorofonepointzerothefactorstaysandthedrainisthesprintdrain", 300),
            growthTest("atriceratopshatchlingthatfloatsstillfor200tickslosesatwelfthofitsstamina", 400),
            growthTest("anadulttriceratopsinwateroneblocktooshallowtoswimlosesnone", 400),
            ownGrowthTest("aswimmergetsnostaminabackanddoesnotstarttorest", 700),
            ownGrowthTest("ananimalthatrestswhenthewaterrisesstopsitsrestanddrains", 600),
            ownGrowthTest("ananimalthatfightsinplaceinthewaterdoesnotsprintanddoesnotseekthebank", 400),
            ownGrowthTest("ahunterbetweentwopathsdoesnotseekthebank", 400),
            ownGrowthTest("ahuntingswimmerbelowathirddoesnotseekthebank", 400),
            ownGrowthTest("atiredthirstyswimmergoestothebankbeforeitswater", 1500),
            trackTest("atiredgallimimusswimstothenearestbanktenblocksawaynottothefarone", 1500),
            trackTest("atiredswimmergetstoabanktwentyfiveblocksaway", 3000),
            ownGrowthTest("itclimbsoutanddoesnotswimagainuntiltwothirds", 2000),
            growthTest("theflagclearsonlandattwothirds", 200),
            ownGrowthTest("abanksearchendsinthetickinwhichafightstarts", 1500),
            ownGrowthTest("afterafailedsearchathirstyswimmermaywalktoitswater", 600),
            ownGrowthTest("thebanksearchendsonarrival", 1000),
            ownGrowthTest("inalakewithnobankitkeepsitsgoalandsearchesonceper200ticks", 1400),
            ownGrowthTest("twentytiredswimmerswiththesameidphasestartatmosttwosearchesinonetick", 400),
            ownGrowthTest("thetiredflagsurvivessaveandload", 200),
            ownGrowthTest("onanunevenbankatiredswimmergetsoutattheonlylowplace", 1500),
            ownGrowthTest("fourtiredswimmersgetoutatthesameexit", 5000),
            ownGrowthTest("atiredswimmergoestotheopenbanknottotheonebehindanelectricfence", 2000),
            ownGrowthTest("atiredswimmergoesonwiththewayofitsclimbout", 1500),
            ownGrowthTest("atiredcalfgoestothebanknottoitsparent", 1500),
            growthTest("ashelfinthewaterisabankanddrygroundbehindthewallisnone", 200),
            ownGrowthTest("abankinachunkthatdoesnottickisnotfoundandnochunkloads", 200),
            trackTest("avelociraptorinachaseswimsoneandahalftimesasfastasacalmone", 500),
            trackTest("atyrannosaurusinachaseswimsoneandahalftimesasfastasacalmone", 500),
            trackTest("adilophosaurusinachaseswimsoneandahalftimesasfastasacalmone", 500),
            ownGrowthTest("ahungryhunterwithnopreygoestothebankwhenitsstaminaisempty", 1000),
            ownGrowthTest("astarvinganimalthatistiredfromaswimrestsandthengoestoitsfood", 2500),
            ownGrowthTest("ahungryanimalwithhalfitsstaminarestsonuntilitmayswim", 2500),
            trackTest("afollowerthatistiredfromaswimrestswhileitsherdtravels", 1500),
            trackTest("aherdleaderkeepswatchonlandandnotwhileitfloats", 1000),
            // The walk backward (F2.1), registered by GameTestInit.
            ownGrowthTest("atriceratopsleavingafeederinafourwidepenbacksuntilitisclearthenwalksoff", 1200),
            ownGrowthTest("withawallbehindititdoesnotback", 200),
            ownGrowthTest("atriceratopsleavingitswaterbackstoo", 400),
            ownGrowthTest("ananimalthatleavesfoodonthegrounddoesnotgobacktoit", 1600),
            ownGrowthTest("ananimalthatcannotbackwalksofffromfoodontheground", 2400),
            ownGrowthTest("awadinganimaldoesnotbackfromthewateratitsfeet", 400),
            ownGrowthTest("ananimaldoesnotbackbetweentwobitesofastack", 1600),
            ownGrowthTest("ahungryanimaldoesnotbackbetweentwoitems", 1000),
            ownGrowthTest("ahungryanimaldoesnotstaywhereitsfoodwas", 400),
            ownGrowthTest("ananimaldoesnotbackbetweentwoslotsofafeeder", 1600),
            ownGrowthTest("aherdatonefeederbacksintonobody", 2400),
            ownGrowthTest("intheopenitbacksuntilitsfrontistwoblocksfromthefeeder", 200),
            ownGrowthTest("areversewithnootherendtakessixtyticks", 200),
            ownGrowthTest("aturnedbodybacksinitsownlineanddoesnotturn", 200),
            ownGrowthTest("areverseoneblockfromarimendswitheveryfootprintcolumnonground", 200),
            ownGrowthTest("itbacksdownaoneblockstepandstandsbelow", 200),
            ownGrowthTest("astairupbehinditstopsthereverse", 200),
            ownGrowthTest("afencebehinditstopsthereverse", 200),
            ownGrowthTest("anelectricfencebehinditstopsthereverse", 200),
            ownGrowthTest("firebehinditstopsthereverse", 200),
            ownGrowthTest("deepwaterbehindgivesnoreverse", 200),
            ownGrowthTest("awalkthatbeginsinthereversegoesonafterit", 300),
            ownGrowthTest("agallimimuswithitsthreatbehindneverbacks", 200),
            ownGrowthTest("athreatthatappearsbehindstopsthereversewithinonetick", 200),
            ownGrowthTest("acalfbehinditstopsthereverse", 200),
            ownGrowthTest("abodyattherearflankstopsaslantedreverse", 200),
            ownGrowthTest("aboatbehinditstopsthereverse", 200),
            ownGrowthTest("aneighbouroneachsidedoesnotstopthereverse", 200),
            ownGrowthTest("nosecondreversewithin100ticks", 400),
            ownGrowthTest("maxblockszeroturnsitoff", 100),
            ownGrowthTest("theflagiswrittentwiceperreverse", 200),
            ownGrowthTest("thereverseendswhentheanimaldies", 100),
            growthTest("ahatchlingatthefootofastepstopsthereverse", 200),
            ownGrowthTest("alonelabhatchlingdoesnotbackoutofitshome", 100),
            // The test tools of F2.2 and the feeder scan, registered by GameTestInit.
            new TestEntry("thegametestserverrunswithapathbudgetofonethousand",
                    HerdGameTests.ARENA, 20, GameTestEnvironments.DEFAULT_KEY, true),
            ownGrowthTest("inanenvironmentwiththevaluefourthebudgetreadsfour", 20),
            ownGrowthTest("afteranenvironmentwiththevaluefourthebudgetreadsonethousandagain", 20),
            growthTest("thewalkverdictfailsforabodyinsideafixtureblock", 40),
            growthTest("thewalkverdictfailsforastepthatnoanimaltakes", 20),
            growthTest("thewalkverdictfailsforadeadandforaremovedanimal", 20),
            growthTest("theendofatestisnolossofawatchedanimal", 20),
            growthTest("ajumpoverafenceandafallofsixblockspassthewalkverdict", 600),
            ownGrowthTest("aloadatthedistanceofajourneytargetiscaught", 400),
            growthTest("atestthatsharesitsenvironmentgetsnochunkloadwatch", 20),
            ownGrowthTest("thechunkloadwatchcatchesaplainblockreadpasttheedgeandnamesitsline", 400),
            ownGrowthTest("adinosaurattheedgeoftheloadedlandscansforfeedersandloadsnochunk", 400),
            ownGrowthTest("afeederinloadedlandisstillfound", 200),
            growthTest("themovemetricsreadascriptedwalk", 20),
            new TestEntry("aherdsceneoffiftyisoneherdoffifty", HerdScenes.FIELD, 1200,
                    environment("aherdsceneoffiftyisoneherdoffifty"), true, true),
            // How a path search runs and ends (F2.2), registered by GameTestInit. Each watches chunk loads.
            ownGrowthTest("awalkcountsitssearches", 400),
            ownGrowthTest("thenavigationtellshowitslastsearchended", 40),
            ownGrowthTest("tenloneanimalsthatallwantapathinoneticksearchfourpertickandallwalkwithinfiveticks", 400),
            ownGrowthTest("arefusedneedwalkkeepsitsgoalandwritesnocannotreachtime", 400),
            ownGrowthTest("fiveanimalsthateachaskfortwowaysineachtickallgetapath", 40),
            ownGrowthTest("ananimalonaleadkeepsitspathwhileitsnextsearchisrefused", 100),
            ownGrowthTest("ahunterneartheendofitspathkeepsthatpathwhileitsnextsearchisrefused", 300),
            ownGrowthTest("arefusedsecondtrynearwaterrunsinalatertick", 40),
            ownGrowthTest("ahunterononeroutewhosesecondtryforanewgoalisrefusednevergetstheoldrouteasthepathtothenewgoal", 40),
            ownGrowthTest("arefusedledgesearchmarksnoledgefailedandgoesoninthenexttick", 200),
            ownGrowthTest("aswimmerwhoseclimboutsearchisrefusedasksagaininthenexttick", 500),
            trackTest("arefusedbanksearchclosesnobank", 300),
            ownGrowthTest("arefusedplanafterablockchangekeepsthepathandrunsinthenexttick", 40),
            ownGrowthTest("achangedgoalinthetickofafailedsearchisrefusedandrunsinthenexttick", 40),
            ownGrowthTest("aboxedinanimalfailsatmostonenewsearchpertick", 40),
            ownGrowthTest("asecondtryforthesametargetisnotthrottled", 40),
            ownGrowthTest("abrachiosaurussearchvisitsnomorenodesthanitscap", 40),
            ownGrowthTest("asearchonlandbesideashallowpondstopsattwohundredplaces", 40),
            ownGrowthTest("asearchthatcomestodeepwaterlooksatmorethantwohundredplaces", 40),
            trackTest("eachspeciesstillfindsatwentyfourblockleg", 40),
            ownGrowthTest("anadulttyrannosaurusbesideawallandanadultbrachiosaurusinadoorwaythreewideeachfindapathonthefirstsearch", 500),
            ownGrowthTest("agallimimusstandinginacactuspatchwalksoutofit", 400),
            ownGrowthTest("agallimimusstandinginpowdersnowwalksoutofit", 600),
            ownGrowthTest("agallimimusstandinginafirewalksoutofit", 400),
            new TestEntry("withthecompareswitchonthecolumncachematchesinthecorridor", HerdGameTests.CORRIDOR, 100,
                    environment("withthecompareswitchonthecolumncachematchesinthecorridor"), true, true),
            ownGrowthTest("aswimmerinshallowwatergetsthesamenodeswiththecacheonandoff", 100),
            trackTest("aloneadultbrachiosauruswalksafixedroutewiththecacheonandoffonthesamepathwithfewerthantwentythousandblockreads", 1200),
            ownGrowthTest("ablockplacedontheroutebetweentwosearcheschangesthesecondpath", 40),
            ownGrowthTest("withtworoutestheleadertakestheroomierturn", 500),
            ownGrowthTest("withonerouteittakesthetightturnandarrives", 500),
            ownGrowthTest("awindingonlyroutewiththreetightturnsthatfitsthesearchrangeisstillfound", 40),
            new TestEntry("withitsonlyroutethroughtheavoidedcellsthesearchstillfindsit", HerdScenes.FIELD, 40,
                    environment("withitsonlyroutethroughtheavoidedcellsthesearchstillfindsit"), true, true),
            new TestEntry("ananimalkeepsitspathwhenthewayrounddoesnotreachitsgoal", HerdScenes.FIELD, 40,
                    environment("ananimalkeepsitspathwhenthewayrounddoesnotreachitsgoal"), true, true),
            ownGrowthTest("awideanimalstilltakesslantedstepsbesideaplacethatpaidaprice", 40),
            ownGrowthTest("asearchwithjourneylimitsplansnojumpandnoswimtothatgoalandbothtoanothergoal", 40),
            ownGrowthTest("whenthelimitsofitsgoalgetlowerapathinusewithajumpaheadisgivenupandonewithnonestays", 40),
            ownGrowthTest("agallimimusonafencegoesoverthecornerpostandnotacrossthecorner", 300),
            ownGrowthTest("nosearchrunsbelowtheworldfloor", 40),
            // How an animal walks along its path (F2.2), registered by GameTestInit. Each watches chunk loads.
            ownGrowthTest("adinosaurofwholenumberwidthadvancesthrougheverynode", 3600),
            ownGrowthTest("withitsfirstpointbehinditananimalmakesnomoveawayfromthegoalinthefirsttenticks", 200),
            ownGrowthTest("onopengroundatriceratopswalksastraightlinetoalaternode", 500),
            ownGrowthTest("theshortcutdoesnotcutacornerintoatrunk", 1600),
            ownGrowthTest("theshortcutisrefusedacrossafencearimandlava", 1800),
            ownGrowthTest("agallimimusaimssquarethroughanopengatefromthreeblocksbefore", 600),
            ownGrowthTest("aclosedgatechangesnothingandstaysclosed", 600),
            ownGrowthTest("theaimendsoneblockpastthegate", 400),
            ownGrowthTest("atriceratopsclimbsaslabpathoneslabatatimeanddoesnotstall", 700),
            // The leaves and logs that a body breaks (F2.2), registered by GameTestInit. Each reads the one work
            // queue of the level, so each has an environment of its own.
            trackTest("arunningtyrannosaurusbreakstheleavesitsbodytouchesontwentyblocksofwoodwiththedropsofvanilla", 400),
            trackTest("nostackisoveritslimit", 40),
            trackTest("notickbreaksmorethaneightleavesinthelevel", 400),
            trackTest("notickhasmorethanonebreaksoundforoneanimal", 400),
            trackTest("awalkingtyrannosaurusbreaksnone", 500),
            trackTest("ayoungonebelowitsgrowthvaluepassesandbreaksnone", 1200),
            trackTest("onaclimbtheleavesastephigherbreaktoo", 400),
            trackTest("withmobgriefingoffnothingbreaksandalogstayssolid", 400),
            trackTest("achargingtriceratopsthatcomesatawholelogfromthreeblocksawaybreaksitandpassesandacalmoneisstopped", 400),
            trackTest("aslantedchargetakesonlythelogsinitsway", 40),
            trackTest("onehundredleafdropswaitthestopsteprunsandtheworldholdsthesameitems", 40),
            trackTest("withnostopstepthesamedropsaremissing", 40),
            // The stuck detector and its ladder (F2.2), registered by GameTestInit. Each watches chunk loads.
            ownGrowthTest("ananimalheldforsixtyticksstartstheladder", 800),
            ownGrowthTest("amemberwaitingbehindamatedoesnot", 700),
            ownGrowthTest("atriceratopsthatdrinksforthewholeclipwithawalktargettenblocksawayneverstartstheladder", 400),
            ownGrowthTest("thesameanimalbehindablockitcannotpassstartsitatsixtycountedticks", 300),
            ownGrowthTest("astuckvelociraptorwithtwoequallanesnevertakesthecactuslane", 1200),
            ownGrowthTest("overtenepisodesitdoesnottakethesamelaneeverytime", 2600),
            ownGrowthTest("astuckanimalreachesthesnaprungandcontinues", 900),
            ownGrowthTest("astuckraptorwithfreespotsonlyoutsideitsfencestaysinside", 1200),
            ownGrowthTest("withonefreespotinsideitgoesthere", 1200),
            ownGrowthTest("ananimalthatstepturnsisnotstuck", 500),
            ownGrowthTest("atriceratopsatitsslowestwalkisnotstuck", 900),
            // The two boxes of an animal (F2.2), registered by GameTestInit. Those with an environment of
            // their own watch chunk loads.
            growthTest("eachadulthastheboxandeyeheightofthetableinbothsizemodes", 20),
            ownGrowthTest("anadultbrachiosauruswalksthroughagapthreewideandsixhigh", 400),
            ownGrowthTest("andfindsnopaththroughagaptwowide", 200),
            ownGrowthTest("anadultbrachiosaurusclimbsatwoblockbank", 400),
            growthTest("anarrowateachpartofabrachiosaurushurtsit", 60),
            growthTest("anarrowatthesideofagallimimusoutsideitsmovementboxhurtsit", 40),
            growthTest("auseattheheadpartreachestheanimal", 20),
            growthTest("ahitattheheadpartisahitattheanimal", 20),
            growthTest("ahalfgrownbrachiosaurushaspartsofitsownsizeandaftergrowthofthenewsize", 20),
            growthTest("aftersaveandloadtheanimalhasitspartsonceandnopartisinthesave", 40),
            growthTest("abrachiosauruswithitsheadinarooftakesnosuffocationdamage", 80),
            growthTest("agallimimuswithitseyesinstonestilldoes", 60),
            growthTest("agrowingtriceratopsbesideafenceneveroverlapsit", 500),
            growthTest("agallimimusunderaroofbetweenitsboxtopanditsheadstopsgrowingbeforeitsheadtouches", 350),
            growthTest("ahalfgrownbrachiosaurusunderaroofstopsgrowingatthesizewhosebodyboxfitsunderit", 350),
            ownGrowthTest("agallimimusherdkeepsitsdistancesofbeforethemovementbox", 600),
            growthTest("aswimminggallimimusofsizeonepointtwogoesthroughaboatandoneofsizeonedoesnot", 320),
            growthTest("ananimalwhosechunkunloadstakesitspartswithit", 20),
            growthTest("agallimimusthattouchesawallstepsasideandgrows", 40),
            growthTest("aboatonlandtakesnogallimimuswithawiderbody", 20),
            // Weapons, potions and searches at the body box (F2.2), registered by GameTestInit. The one
            // with an environment of its own sets the clock.
            growthTest("apiercingbolthurtstwoanimalsinalineandnotthethird", 40),
            growthTest("anarrowthatdoesnodamagefallsinfrontoftheanimal", 40),
            growthTest("awitherskullandashulkerbulletataneckgivetheireffects", 40),
            growthTest("asplashpotionthatbreaksataneckworksinfull", 20),
            growthTest("alingeringpotionthatbreaksataneckreachestheanimal", 60),
            growthTest("afishinghookataneckholdstheanimal", 20),
            growthTest("aspearchargeatapartpushestheanimalandwearsthespearonce", 20),
            growthTest("aspearheldagainstarunningvelociraptorhurtsitatitshead", 20),
            growthTest("aspectatorwhoclicksapartlooksthroughtheanimal", 20),
            growthTest("aspearjabcountsoncefortheanimalanditspart", 20),
            growthTest("aspinwithriptideintoaneckhitsonceandbouncesoff", 20),
            growthTest("azombiereachesthebodyandnotonlythemovementbox", 20),
            growthTest("alabhatchlingseesanadultfromitsbodybox", 80),
            ownGrowthTest("ahungryvelociraptorwithmeatinreachofitsbodystartsnohunt", 120),
            // The leaf rule (F2.2), registered by GameTestInit.
            ownGrowthTest("agallimimuswalksthroughaleafwallandfindsapaththroughit", 400),
            ownGrowthTest("apigdoesneither", 200),
            ownGrowthTest("agallimimuswalksunderathreehighcanopy", 400),
            ownGrowthTest("agallimimuswalkstenblocksthroughfloorlevelleavesanditsheightneverrises", 400),
            ownGrowthTest("thesameanimalstillclimbsafullblock", 400),
            ownGrowthTest("apigstilljumpsataleafblock", 400),
            ownGrowthTest("agallimimusjumpsafenceunderleaves", 400),
            ownGrowthTest("aspecieswiththesolidmodeisstoppedbyleaves", 200),
            ownGrowthTest("withmobgriefingoffabreakerstillpassesleaves", 400),
            growthTest("magmaunderleavesisahazardforananimalthatgoesthroughthem", 20),
            ownGrowthTest("withtheruleonandoffacowandazombiegetthesamepathnodesandbotharrive", 1000),
            ownGrowthTest("anexplosionbesideleavesrunsnodinosaurbranch", 40),
            ownGrowthTest("adinosaurseesthroughleavesandazombiedoesnot", 40),
            ownGrowthTest("leavesthatuseupthesightrangehidetheprey", 40),
            ownGrowthTest("astonebehindleaveshidestheprey", 40),
            ownGrowthTest("ahungryvelociraptorhuntsacowbehindabush", 600),
            ownGrowthTest("atyrannosaurusunderanoakbitesaplayertwoblocksaway", 300),
            ownGrowthTest("avelociraptorreachesacowinlowleaves", 600),
            ownGrowthTest("agallimimuseatsatafeederbehindaleaf", 600),
            // One box for paths, guard and probes (F2.2), registered by GameTestInit.
            ownGrowthTest("aherdoffourtriceratopsleavesthewaterbyanexitthreewide", 5000),
            ownGrowthTest("aloneanimalandaherdmembergetthesamepaththroughagaptwowide", 600),
            ownGrowthTest("acarpetunderaroofthreehighstopsnoherdmember", 600),
            ownGrowthTest("aherdgallimimuswalksthroughanopendoor", 600),
            ownGrowthTest("aherdmemberneverentersagaplowerthanitsbox", 800),
            ownGrowthTest("aloneanimalneverentersagaplowerthanitsbox", 800),
            ownGrowthTest("aherdgallimimusstandsinleavesanditsstandtestsaysfree", 600),
            ownGrowthTest("alilypadonwaterisstillreadasacoverandalilypadonlandisnot", 600),
            ownGrowthTest("abrachiosaurusthatissteeredatafencedoesnotstepontoit", 1000),
            ownGrowthTest("aherdbrachiosaurusthatissteeredatafencedoesnotstepontoit", 1000),
            ownGrowthTest("atriceratopsthatissteeredatasunkfencedoesnotstepontoit", 700),
            ownGrowthTest("atriceratopsstillstepsontoaslabandacarpet", 700),
            ownGrowthTest("aherdmemberthatissteeredatalowgapstopsbeforeit", 400),
            ownGrowthTest("aherdgallimimuswalksroundthebendofalaneonewide", 500),
            ownGrowthTest("agallimimuswalksonwhereitspathturnsbeforeahopper", 500),
            ownGrowthTest("aherdmemberstopsbeforeapillarthatissetinitsway", 400),
            ownGrowthTest("abrachiosaurusdoesnotstepontoafencethatendsatastonewall", 400),
            ownGrowthTest("abrachiosaurusslidespasttheendofawallanddoesnotstepontoit", 700),
            ownGrowthTest("abrachiosauruswalksalongarowofhoppersandrounditsend", 900),
            ownGrowthTest("aherdbrachiosauruswalksalongcobblestonewallsandroundtheirend", 900),
            ownGrowthTest("aherdgallimimusthatissteeredatahopperwalksroundit", 1200),
            ownGrowthTest("aherdgallimimusthatissteeredatatrunkwalksroundit", 1200),
            ownGrowthTest("agallimimusgoesroundapillarthatissetonitsstraightwaytoajump", 400),
            ownGrowthTest("aleadendstherunofastuckanimal", 400),
            ownGrowthTest("ananimalonaleadisnotstuck", 500),
            ownGrowthTest("ananimalthatgoestoanotherdimensionleavesitsherdanditsbond", 120),
            ownGrowthTest("anewgoalendstherunofastuckanimal", 400),
            ownGrowthTest("aparentbehindawallwinsoverastrangerinsight", 240),
            ownGrowthTest("arunbehindamateendsintime", 500),
            ownGrowthTest("arunnergoesroundafirethatcomesrightinfrontofit", 400),
            ownGrowthTest("arunnerthatmustturnrightbeforeawalldoesnottouchit", 500),
            ownGrowthTest("arunningvelociraptorkeepsitsspeedupastair", 300),
            ownGrowthTest("atriceratopsthatstoppedbeforeitstargetstartsnoladder", 1800),
            trackTest("attheedgeoftheloadedlandaleafandalogstayandnochunkloads", 400),
            ownGrowthTest("awideanimalbetweentwofencesissetonthemiddleofablock", 900),
            ownGrowthTest("lavathatcomesrightinfrontofarunnerstopsit", 300),
            ownGrowthTest("nosnapsetsasmallraptoroutsideahighsecurityfence", 900),
            ownGrowthTest("nosnapsetsasmallraptoroutsidealowsecurityfence", 900),
            ownGrowthTest("aherddilophosaurusthatissteeredalongadamonewidereachesitsend", 600),
            ownGrowthTest("abrachiosaurusthatisshovedatafencestillstepsontoit", 200),
            // The turns of an animal (F2.2), registered by GameTestInit. Each watches chunk loads.
            ownGrowthTest("anadulttriceratopsturnsroundinadeadendfivewideandbacksoutofonethreewide", 900),
            ownGrowthTest("atriceratopsthatpausesinalanethreewidebacksoutbeforeitturns", 1500),
            ownGrowthTest("atriceratopsthatateattheendofalanethreewidebacksoutbeforeitturns", 1800),
            ownGrowthTest("ahalfsizeoneturnsintheonethreewide", 700),
            ownGrowthTest("asinglepostinsidetheturnmakestheadultbackout", 700),
            ownGrowthTest("abrachiosaurusthatturnsroundinapenstepsthroughtheturn", 400),
            ownGrowthTest("atriceratopswithawallrightbehinditturnswithnoshuffle", 200),
            ownGrowthTest("aturnonthespotbeginsfromthewaythatthebodyfaces", 260),
            ownGrowthTest("anadultbrachiosaurusreadstightgroundinapenandnotintheopen", 100),
            ownGrowthTest("nospeciesturnswithstilllegs", 2000),
            ownGrowthTest("ananimalheldatawallstillturnstoitsnextpoint", 400),
            ownGrowthTest("atfullrunonaquartercircleatyrannosaurushasaradiusoffourtosixblocksandaraptorofoneandahalftothree", 400),
            ownGrowthTest("atwalkingpacebothturnattheirtoprates", 400),
            // How an animal gathers speed and brakes (F2.2), registered by GameTestInit.
            ownGrowthTest("abrachiosaurusreachesitswalkspeedafteraboutthirtyticksandagallimimusafteraboutsix", 150),
            ownGrowthTest("eachspeciesbrakestorestintwothirdsofitsstarttime", 200),
            ownGrowthTest("whenitsgoalisreachednospeciesstopsinonetick", 500),
            ownGrowthTest("nospeciesstartsinonetick", 500),
            ownGrowthTest("atyrannosaurusthatrunsalongawallwithacornerslowsbeforeitnevertouchesthewallspeedsupandarrives", 400),
            ownGrowthTest("ahunterturnsatapencorneranddoesnottouchthefence", 300),
            ownGrowthTest("ahunterturnsatacornerofstoneanddoesnottouchthewall", 300),
            ownGrowthTest("arunningtriceratopsreachesagoalinonecurveanddoesnotcircleit", 300),
            trackTest("atiredgallimimusfallsbacktoawalk", 200),
            trackTest("ahunterbesidepreythatitcannotbitedowntires", 350),
            // The scale scenes (F2.2), registered by GameTestInit.
            scaleScene("aherdoftwelvewalksthestrip"),
            scaleScene("aherdoftwentywalksthestrip"));

    private static TestEntry caveTest(String id) {
        return new TestEntry(id, HerdGameTests.FOREST, 20, GameTestEnvironments.DEFAULT_KEY, true);
    }

    /** A cave test with no barrier roof, which would turn its bare column into a roofed cave. */
    private static TestEntry openSkyCaveTest(String id) {
        return new TestEntry(id, HerdGameTests.FOREST, 20, GameTestEnvironments.DEFAULT_KEY, true,
                true);
    }

    /**
     * A required growth test in the shared environment {@link #GROWTH}, under an open sky: a body
     * that is higher than the arena may not grow under vanilla's barrier roof.
     */
    private static TestEntry growthTest(String id, int maxTicks) {
        return new TestEntry(id, HerdGameTests.ARENA, maxTicks, GROWTH, true, true);
    }

    /** A growth test with a fire: vanilla's barrier roof keeps off the rain, which puts a fire out. */
    private static TestEntry dryGrowthTest(String id, int maxTicks) {
        return new TestEntry(id, HerdGameTests.ARENA, maxTicks, GROWTH, true);
    }

    /** A growth test in the track arena, in an environment of its own, named after the test. */
    private static TestEntry trackTest(String id, int maxTicks) {
        return new TestEntry(id, HerdGameTests.TRACK, maxTicks, environment(id), true, true);
    }

    /** A growth test in an environment of its own, named after the test. */
    private static TestEntry ownGrowthTest(String id, int maxTicks) {
        return new TestEntry(id, HerdGameTests.ARENA, maxTicks, environment(id), true, true);
    }

    /**
     * A scale scene of one herd on the strip, alone in an environment named after the scene; add
     * that name to {@link #SCALE_SCENE_ENVIRONMENTS} too.
     */
    private static TestEntry scaleScene(String id) {
        return new TestEntry(id, HerdScaleGameTests.STRIP, HerdScaleGameTests.STRIP_MAX_TICKS,
                environment(id), true, true, HerdScaleGameTests.SMALL_PADDING);
    }

    private static TestEntry fossilTest(String id, int maxTicks) {
        return new TestEntry(id, HerdGameTests.ARENA, maxTicks, GameTestEnvironments.DEFAULT_KEY,
                true);
    }

    private static final RegistrySetBuilder BUILDER = new RegistrySetBuilder()
            .add(Registries.TEST_ENVIRONMENT, ModGameTestProvider::environments)
            .add(Registries.TEST_INSTANCE, ModGameTestProvider::instances);

    /**
     * Creates the provider; the NeoForge data run makes it through {@code createProvider}.
     *
     * @param output     where the data run writes the files
     * @param registries the registries the test instances refer to
     */
    public ModGameTestProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, BUILDER, Set.of(Constants.MODID));
    }

    /** A name of its own: the world gen provider has the inherited one, "Registries", already. */
    @Override
    public String getName() {
        return "Project Nublar GameTests";
    }

    /**
     * Registers each mod environment the tests name as an empty {@code minecraft:all_of}, except
     * the {@link #TURBO_ENVIRONMENTS}, which get the turbo environment
     * ({@code projectnublar:machine_turbo}), the {@link #NETWORK_LOOKUP_ENVIRONMENTS}, which get
     * the network lookup environment ({@code projectnublar:machine_network_lookup}), the
     * {@link #CONFIG_ENVIRONMENTS}, which get their config environment
     * ({@code projectnublar:common_config}), the {@link #SERVER_CONFIG_ENVIRONMENTS}, which get
     * their server config environment ({@code projectnublar:server_config}), the
     * {@link #SPECIES_RECORD_ENVIRONMENTS}, which get the environment that puts the species records
     * back ({@code projectnublar:species_records}), the {@link #SCALE_SCENE_ENVIRONMENTS}, which get
     * that one with the path budget of a normal world and the growth clock environment, the
     * {@link #CONFIG_SWITCH_ENVIRONMENTS}, which get their switch environment
     * ({@code projectnublar:common_config_switch}), the {@link #CLOCK_ENVIRONMENTS}, which get
     * the growth clock environment ({@code projectnublar:growth_clock}), {@link #PEACEFUL}, which
     * gets vanilla's {@code minecraft:difficulty} and the growth clock environment, and the
     * {@link #NO_GRIEFING_ENVIRONMENTS}, which get vanilla's {@code minecraft:game_rules}.
     */
    private static void environments(BootstrapContext<TestEnvironmentDefinition<?>> context) {
        TESTS.stream()
                .map(TestEntry::environment)
                .filter(key -> key.identifier().getNamespace().equals(Constants.MODID))
                .distinct()
                .forEach(key -> context.register(key, environmentFor(key)));
    }

    private static TestEnvironmentDefinition<?> environmentFor(
            ResourceKey<TestEnvironmentDefinition<?>> key) {
        if (TURBO_ENVIRONMENTS.contains(key)) {
            return new TurboTestEnvironment();
        }
        if (NETWORK_LOOKUP_ENVIRONMENTS.contains(key)) {
            return new NetworkLookupTestEnvironment();
        }
        if (CLOCK_ENVIRONMENTS.contains(key)) {
            return new GrowthClockTestEnvironment();
        }
        if (PEACEFUL.equals(key)) {
            return new TestEnvironmentDefinition.AllOf(
                    new TestEnvironmentDefinition.SetDifficulty(Difficulty.PEACEFUL),
                    new GrowthClockTestEnvironment());
        }
        if (NO_GRIEFING_ENVIRONMENTS.contains(key)) {
            GameRuleMap rules = GameRuleMap.of();
            rules.set(GameRules.MOB_GRIEFING, false);
            return new TestEnvironmentDefinition.SetGameRules(rules);
        }
        if (SPECIES_RECORD_ENVIRONMENTS.contains(key)) {
            return new HerdScenes.SpeciesRecordsEnvironment();
        }
        if (SCALE_SCENE_ENVIRONMENTS.contains(key)) {
            return new TestEnvironmentDefinition.AllOf(
                    new HerdScenes.SpeciesRecordsEnvironment(),
                    new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4"),
                    new GrowthClockTestEnvironment());
        }
        CommonConfigTestEnvironment config = CONFIG_ENVIRONMENTS.get(key);
        if (config != null) {
            return config;
        }
        ServerConfigTestEnvironment serverConfig = SERVER_CONFIG_ENVIRONMENTS.get(key);
        if (serverConfig != null) {
            return serverConfig;
        }
        CommonSwitchTestEnvironment configSwitch = CONFIG_SWITCH_ENVIRONMENTS.get(key);
        if (configSwitch != null) {
            return configSwitch;
        }
        return new TestEnvironmentDefinition.AllOf(List.of());
    }

    /**
     * Registers one function test instance per entry.
     *
     * @throws IllegalStateException if the entries and the functions of {@link GameTestInit},
     *                               {@link GeneTestInit} and {@link PowerTestInit} differ, so a
     *                               test added in one place only stops the data run
     */
    private static void instances(BootstrapContext<GameTestInstance> context) {
        checkEveryFunctionHasAnEntry();
        HolderGetter<TestEnvironmentDefinition<?>> environments =
                context.lookup(Registries.TEST_ENVIRONMENT);
        for (TestEntry test : TESTS) {
            ResourceKey<Consumer<GameTestHelper>> function =
                    ResourceKey.create(Registries.TEST_FUNCTION, Constants.modLoc(test.id()));
            TestData<Holder<TestEnvironmentDefinition<?>>> data = new TestData<>(
                    environments.getOrThrow(test.environment()), Constants.modLoc(test.template()),
                    test.maxTicks(), SETUP_TICKS, test.required());
            if (test.openSky() || test.padding() > 0) {
                data = new TestData<>(data.environment(), data.structure(), data.maxTicks(),
                        data.setupTicks(), data.required(), data.rotation(), data.manualOnly(),
                        data.maxAttempts(), data.requiredSuccesses(), test.openSky(), test.padding());
            }
            ResourceKey<GameTestInstance> instance =
                    ResourceKey.create(Registries.TEST_INSTANCE, Constants.modLoc(test.id()));
            context.register(instance, new FunctionGameTestInstance(function, data));
        }
    }

    private static void checkEveryFunctionHasAnEntry() {
        Set<String> functions = new LinkedHashSet<>();
        for (RegistrySupplier<Consumer<GameTestHelper>> function : GameTestInit.TEST_FUNCTIONS) {
            functions.add(function.getId().getPath());
        }
        for (RegistrySupplier<Consumer<GameTestHelper>> function : GeneTestInit.TEST_FUNCTIONS) {
            functions.add(function.getId().getPath());
        }
        for (RegistrySupplier<Consumer<GameTestHelper>> function : PowerTestInit.TEST_FUNCTIONS) {
            functions.add(function.getId().getPath());
        }
        Set<String> entries = TESTS.stream()
                .map(TestEntry::id)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (!functions.equals(entries)) {
            throw new IllegalStateException("GameTestInit, GeneTestInit and PowerTestInit register "
                    + functions + " but ModGameTestProvider lists " + entries);
        }
    }

    /** A required herd test in an empty environment of its own, named after the test. */
    private static TestEntry herdTest(String id, String template, int maxTicks) {
        return new TestEntry(id, template, maxTicks, environment(id), true);
    }

    /**
     * An optional herd test in an empty environment of its own: it runs and reports, but its
     * failure does not fail the run (the class Javadoc lists why each one is optional).
     */
    private static TestEntry optionalHerdTest(String id, String template, int maxTicks) {
        return new TestEntry(id, template, maxTicks, environment(id), false);
    }

    /**
     * A required species test in the herd arena, in an empty environment of its own, named after
     * the test, with a time limit of {@link #SPECIES_TEST_TICKS}.
     */
    private static TestEntry speciesTest(String id) {
        return new TestEntry(id, HerdGameTests.ARENA, SPECIES_TEST_TICKS, environment(id), true);
    }

    /** A required machine test in the herd arena and {@code minecraft:default}. */
    private static TestEntry machineTest(String id, int maxTicks) {
        return new TestEntry(id, HerdGameTests.ARENA, maxTicks, GameTestEnvironments.DEFAULT_KEY,
                true);
    }

    /** A required machine test with its own config batch named after the test. */
    private static TestEntry configuredMachineTest(String id, int maxTicks) {
        return new TestEntry(id, HerdGameTests.ARENA, maxTicks, environment(id), true);
    }

    /**
     * A required test that moves or watches the world's day time, alone in a growth clock
     * environment named after the test; add that name to {@link #CLOCK_ENVIRONMENTS} too.
     */
    private static TestEntry clockTest(String id, int maxTicks) {
        return new TestEntry(id, HerdGameTests.ARENA, maxTicks, environment(id), true);
    }

    private static ResourceKey<TestEnvironmentDefinition<?>> environment(String name) {
        return ResourceKey.create(Registries.TEST_ENVIRONMENT, Constants.modLoc(name));
    }

    /**
     * One test instance.
     *
     * @param id          the test function id and the instance id, the method name in lower case
     * @param template    the structure template under {@code data/projectnublar/structure/}
     * @param maxTicks    the time limit in ticks
     * @param environment the environment, which is also the batch the test runs in
     * @param required    whether a failure fails the GameTest run
     * @param openSky     whether the test has no barrier roof, which vanilla puts on every other one
     * @param padding     the empty blocks, 0 to 128, between the arena and the next test on each of
     *                    its six sides; vanilla clears the whole padded box block by block
     */
    private record TestEntry(String id, String template, int maxTicks,
                             ResourceKey<TestEnvironmentDefinition<?>> environment,
                             boolean required, boolean openSky, int padding) {
        /** A test 5 blocks beside its neighbours, as vanilla places them. */
        TestEntry(String id, String template, int maxTicks,
                  ResourceKey<TestEnvironmentDefinition<?>> environment, boolean required,
                  boolean openSky) {
            this(id, template, maxTicks, environment, required, openSky, 0);
        }

        /** A test under vanilla's barrier roof. */
        TestEntry(String id, String template, int maxTicks,
                  ResourceKey<TestEnvironmentDefinition<?>> environment, boolean required) {
            this(id, template, maxTicks, environment, required, false);
        }
    }
}
