package net.dumbcode.projectnublar.gametest;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.RungChange;
import net.dumbcode.projectnublar.entity.dinosaur.RungChange.Subject;
import net.dumbcode.projectnublar.entity.dinosaur.TuningLine;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.GeneTuning;
import net.dumbcode.projectnublar.item.DebugStick;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of what the Debug Stick says of the mind of a dinosaur (F2.3): why it last changed its
 * activity (audit 872), and what its genes make of its behaviour. {@link DebugToolGameTests} has
 * the other lines of the stick. Run a test with {@code /test run projectnublar:<name>}, where the
 * name is the method name in lower case.
 */
public final class DebugStickGameTests {
    private static final BlockPos MIDDLE = LadderGameTests.MIDDLE;
    private static final BlockPos FEEDER = MIDDLE.east(9);

    /** A block of water in the floor. */
    private static final BlockPos WATER = FEEDER.below();

    private static final BlockPos COW = MIDDLE.west(7);

    /** From the start of a fight to the use of the stick: three seconds and some ticks. */
    private static final int FIGHT_TICKS = 65;

    /** From a gate that a test opens or shuts to the tick after the pick of the rung. */
    private static final int PICK_TICKS = 2;

    private static final double TOLERANCE = 1.0E-6;

    private DebugStickGameTests() {
        throw new AssertionError("No DebugStickGameTests instances");
    }

    // The last change of the activity.

    /**
     * It goes to its feeder. Three seconds after it got its enemy the stick still says why. Then
     * the enemy is gone, and the animal goes on to its feeder.
     */
    public static void
            anAnimalWhoseRealFeedEndsBecauseARealFightStartsShowsBothNamesTheCauseAndTheTime(
                    GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, DrinkGameTests.MORNING);
        PlacedBlocks blocks = new PlacedBlocks(helper).openFeeder(FEEDER, Items.BEEF);
        Dinosaur raptor = fedRaptor(helper);
        Stick stick = new Stick(helper, raptor);
        Mob[] cow = new Mob[1];
        stick.assertChangeLine(Component.translatable("debug.projectnublar.change.none"));
        thenGoesToItsFeeder(helper, blocks.startSequence(), raptor)
                .thenExecute(() -> {
                    stick.assertChange("idle", "feed", cause("feed.due"));
                    cow[0] = LadderGameTests.spawnStill(helper, EntityTypes.COW, COW);
                    LadderGameTests.withstandBites(cow[0]);
                    BrainUtil.setTargetOfEntity(raptor, cow[0]);
                })
                .thenWaitUntil(
                        () -> LadderGameTests.assertInRung(helper, raptor, DinoActivity.FIGHT))
                .thenExecuteAfter(
                        FIGHT_TICKS,
                        () -> {
                            LadderGameTests.assertInRung(helper, raptor, DinoActivity.FIGHT);
                            stick.assertChangeLine(
                                    change(
                                            "feed",
                                            "fight",
                                            because(cause("fight.due"), named(cow[0])),
                                            3));
                            cow[0].discard();
                        })
                .thenWaitUntil(
                        () -> LadderGameTests.assertInRung(helper, raptor, DinoActivity.FEED))
                .thenExecute(() -> stick.assertChange("fight", "feed", cause("fight.over")))
                .thenSucceed();
    }

    /**
     * The gate of its feed rung opens for its water, and goes when it has drunk enough. That of its
     * rest opens when it is tired, and goes when it is rested.
     */
    public static void aRungThatEndsByItselfShowsItsGateThatWentAway(GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, DrinkGameTests.MORNING);
        PlacedBlocks blocks = new PlacedBlocks(helper).water(WATER.getX(), WATER.getZ());
        Dinosaur raptor =
                LadderGameTests.needy(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        LadderGameTests.FULL,
                        LadderGameTests.HALF,
                        MIDDLE);
        Stick stick = new Stick(helper, raptor);
        blocks.startSequence()
                .thenWaitUntil(
                        () -> LadderGameTests.assertInRung(helper, raptor, DinoActivity.FEED))
                .thenExecute(() ->
                        stick.assertChange(
                                "idle",
                                "feed",
                                because(cause("feed.due"), named(helper, Blocks.WATER, WATER))))
                .thenWaitUntil(
                        () -> LadderGameTests.assertInRung(helper, raptor, DinoActivity.IDLE))
                .thenExecute(() -> {
                    helper.assertFalse(
                            LadderGameTests.knows(raptor, MemoryModuleTypeInit.IS_THIRSTY.get()),
                            "it is thirsty still");
                    stick.assertChange("feed", "idle", cause("feed.over"));
                    LadderGameTests.setStamina(raptor, 30);
                    BrainUtil.setMemory(raptor, MemoryModuleTypeInit.IS_TIRED.get(), true);
                })
                .thenWaitUntil(() -> helper.assertTrue(raptor.isResting(), "it does not rest"))
                .thenExecute(() -> {
                    stick.assertChange("idle", "rest", cause("rest.due"));
                    LadderGameTests.setStamina(raptor, 100);
                })
                .thenWaitUntil(
                        () -> LadderGameTests.assertInRung(helper, raptor, DinoActivity.IDLE))
                .thenExecute(() -> stick.assertChange("rest", "idle", cause("rest.over")))
                .thenSucceed();
    }

    /**
     * The feed rung is due all the time. So nothing new opens when the animal comes back to it: the
     * cause is the end of its avoid. Who opens the gate of the avoid names a cow.
     */
    public static void aFallBackToARungThatWasDueAllTheTimeShowsTheGateThatWentAway(
            GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, DrinkGameTests.MORNING);
        Mob cow = LadderGameTests.spawnStill(helper, EntityTypes.COW, COW);
        TestRungs.Rungs rungs = TestRungs.withNothingElse();
        rungs.putRecorder(DinoActivity.FEED);
        rungs.putRecorder(DinoActivity.AVOID);
        TestRungs animal = rungs.spawn(helper, MIDDLE);
        Stick stick = new Stick(helper, animal);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS, () -> animal.open(DinoActivity.FEED))
                .thenExecuteAfter(
                        PICK_TICKS,
                        () -> {
                            stick.assertChange("idle", "feed", cause("feed.due"));
                            animal.open(DinoActivity.AVOID);
                            animal.ladderGates().nameSubject(DinoActivity.AVOID, Subject.of(cow));
                        })
                .thenExecuteAfter(
                        PICK_TICKS,
                        () -> {
                            stick.assertChange(
                                    "feed", "avoid", because(cause("avoid.due"), named(cow)));
                            animal.shut(DinoActivity.AVOID);
                        })
                .thenExecuteAfter(
                        PICK_TICKS,
                        () -> {
                            stick.assertChange("avoid", "feed", cause("avoid.over"));
                            // Nobody names anything this time.
                            animal.open(DinoActivity.AVOID);
                        })
                .thenExecuteAfter(
                        PICK_TICKS, () -> stick.assertChange("feed", "avoid", cause("avoid.due")))
                .thenSucceed();
    }

    /**
     * The prey for which a sleeper gets up is the cause. Then the prey is gone, and its rest was
     * due all the time.
     */
    public static void aSleeperThatGetsUpForClosePreyShowsThatPrey(GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, LadderGameTests.SLEEP_TIME);
        BlockPos bed = HuntRungGameTests.at(3);
        Dinosaur hunter =
                HuntRungGameTests.hunter(helper, LadderGameTests.FULL, LadderGameTests.FULL, bed);
        Stick stick = new Stick(helper, hunter);
        Mob[] pig = new Mob[1];
        new PlacedBlocks(helper)
                .startSequence()
                .thenWaitUntil(() -> HuntRungGameTests.assertSleeps(helper, hunter))
                .thenExecute(() -> {
                    stick.assertChange("idle", "rest", cause("rest.due"));
                    LadderGameTests.setHunger(hunter, LadderGameTests.HALF);
                    pig[0] = HuntRungGameTests.stillPig(helper, bed.east(10));
                })
                .thenWaitUntil(
                        () -> LadderGameTests.assertInRung(helper, hunter, DinoActivity.HUNT))
                .thenExecute(() -> {
                    stick.assertChange("rest", "hunt", because(cause("hunt.due"), named(pig[0])));
                    pig[0].discard();
                })
                .thenWaitUntil(
                        () -> LadderGameTests.assertInRung(helper, hunter, DinoActivity.REST))
                .thenExecute(() -> stick.assertChange("hunt", "rest", cause("hunt.over")))
                .thenSucceed();
    }

    /** It knows its feeder all the time. But one that is tired from a swim rests before it eats. */
    public static void anAnimalThatIsTiredFromASwimShowsThatItsFeedIsOver(GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, DrinkGameTests.MORNING);
        PlacedBlocks blocks = new PlacedBlocks(helper).openFeeder(FEEDER, Items.BEEF);
        Dinosaur raptor = fedRaptor(helper);
        Stick stick = new Stick(helper, raptor);
        thenGoesToItsFeeder(helper, blocks.startSequence(), raptor)
                .thenExecute(() -> {
                    LadderGameTests.setStamina(raptor, 30);
                    raptor.setWaterTired(true);
                })
                .thenWaitUntil(
                        () -> LadderGameTests.assertInRung(helper, raptor, DinoActivity.REST))
                .thenExecute(() -> {
                    LadderGameTests.assertKnowsFeeder(helper, raptor);
                    stick.assertChange("feed", "rest", cause("feed.over"));
                })
                .thenSucceed();
    }

    /** A raptor in the middle of the arena that wants nothing. */
    private static Dinosaur fedRaptor(GameTestHelper helper) {
        return HuntRungGameTests.hunter(helper, LadderGameTests.FULL, LadderGameTests.FULL, MIDDLE);
    }

    /** It gets hungry when it knows its feeder, so it never has a reason to hunt. */
    private static PlacedBlocks.Steps thenGoesToItsFeeder(
            GameTestHelper helper, PlacedBlocks.Steps steps, Dinosaur raptor) {
        return steps.thenWaitUntil(() -> LadderGameTests.assertKnowsFeeder(helper, raptor))
                .thenExecute(() -> LadderGameTests.setHunger(raptor, LadderGameTests.HALF))
                .thenWaitUntil(() -> LadderGameTests.assertGoesTo(helper, raptor, FEEDER));
    }

    // The effects of the genes.

    /** The line after the last one is the first again. */
    public static void aSneakUseShowsOneEffectAndTheNextUseTheNext(GameTestHelper helper) {
        Dinosaur animal =
                GrowthGameTests.place(
                        helper,
                        GrowthGameTests.create(helper, EntityInit.TRICERATOPS.get()),
                        GrowthGameTests.MIDDLE,
                        editedGenome(),
                        1);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            List<Component> expected = linesOfTheEdits();
                            Stick stick = new Stick(helper, animal);
                            stick.player.setShiftKeyDown(true);
                            expected.forEach(stick::assertLineAboveTheHotbar);
                            stick.assertLineAboveTheHotbar(expected.getFirst());
                            helper.assertValueEqual(
                                    DebugToolGameTests.messages(stick.player, false),
                                    List.of(),
                                    "the chat of a player who sneaks");
                            assertIsNoneForASurvivor(helper, animal, expected.get(1));
                            assertRestOfTheTuning(helper, animal.tuning());
                        })
                .thenSucceed();
    }

    /**
     * A Triceratops with another percent for each gene that changes its behaviour, with hyper
     * intelligence, and with the "more aggressive" risk behaviour, which adds 30 to the aggression.
     * None of the edits is a gain that costs another gene.
     */
    private static DinoData editedGenome() {
        LookChoices special =
                new LookChoices(
                        LookChoices.NONE.phenotype(),
                        Optional.empty(),
                        Optional.empty(),
                        List.of("hyper_intelligence"));
        DinoData genome =
                DefaultBase.cleanGenome(EntityInit.TRICERATOPS.get())
                        .withLookChoices(special)
                        .withVariation(moreAggressive());
        genome.setGeneValue(GeneInit.AGGRESSION.get(), -50);
        genome.setGeneValue(GeneInit.STRESS_TOLERANCE.get(), 12);
        genome.setGeneValue(GeneInit.ENERGY.get(), -24);
        genome.setGeneValue(GeneInit.AGILITY.get(), -18);
        genome.setGeneValue(GeneInit.NOCTURNAL.get(), 40);
        genome.setGeneValue(GeneInit.INTELLIGENCE.get(), -20);
        return genome;
    }

    /** Worked out by hand from the base, the spread and the percent of each. */
    private static List<Component> linesOfTheEdits() {
        Component aggression = gene("aggression", "-20");
        Component composure = gene("stress_tolerance", "+12");
        Component energy = gene("energy", "-24");
        Component allThree =
                energy.copy().append(", ").append(aggression).append(", ").append(composure);
        return List.of(
                line("warning_cooldown", "1.07", aggression, "1 - 0.33 u"),
                line("notice_range", "0.97", aggression, "1 + 0.15 u"),
                line("stress_threshold", "52", composure, "50 + 15 u"),
                line("drowsy_chance", "1.03", composure, "1 + 0.25 u"),
                line("retreat_ratio", "0.06", composure, "0 + 0.5 u"),
                line("turn_rate", "9.46", gene("agility", "-18"), "10 × (1 + 0.3 u)"),
                line(
                        "stand_time",
                        "1.2",
                        allThree,
                        "1 × (1 - 0.33 u) × (1 - 0.33 u) × (1 + 0.33 u)"),
                line("stroll_time", "0.92", energy, "1 + 0.33 u"),
                line("stroll_wish", "-0.02", aggression, "0 + 0.1 u"),
                line("check_look_time", "1.06", composure, "1 + 0.5 u"));
    }

    /** A survivor sees nothing, and so its sneak-use takes no line from the holder. */
    private static void assertIsNoneForASurvivor(
            GameTestHelper helper, Dinosaur animal, Component next) {
        ServerPlayer survivor =
                DebugToolGameTests.player(helper, GameType.SURVIVAL, PermissionSet.NO_PERMISSIONS);
        survivor.setShiftKeyDown(true);
        DebugToolGameTests.useStick(survivor, animal);
        helper.assertValueEqual(
                DebugToolGameTests.messages(survivor, true), List.of(), "what a survivor sees");
        Stick stick = new Stick(helper, animal);
        stick.player.setShiftKeyDown(true);
        stick.assertLineAboveTheHotbar(next);
    }

    /**
     * What no line shows: a rating of 1 to 2, less a fifth, and 1.15 times that with hyper
     * intelligence; the nocturnal gene; and the 30 of the risk behaviour on the aggression of -50.
     */
    private static void assertRestOfTheTuning(GameTestHelper helper, GeneTuning tuning) {
        GrowthGameTests.assertNear(
                helper, tuning.intelligence(), 1.5 * 0.8 * 1.15, TOLERANCE, "the intelligence");
        GrowthGameTests.assertNear(
                helper, tuning.nocturnalPercent(), 40, TOLERANCE, "the nocturnal percent");
        GrowthGameTests.assertNear(
                helper, tuning.aggressionPercent(), -20, TOLERANCE, "the aggression percent");
    }

    private static CloneVariation moreAggressive() {
        return new CloneVariation(
                Map.of(),
                1,
                Optional.of(Gender.FEMALE),
                RiskBehaviour.MORE_AGGRESSIVE,
                Map.of(),
                Map.of());
    }

    // The texts.

    private static Component line(String effect, String value, Component genes, String formula) {
        return Component.translatable(
                TuningLine.LINE_KEY,
                Component.translatable("debug.projectnublar.tuning." + effect),
                value,
                genes,
                formula);
    }

    private static Component gene(String name, String percent) {
        return Component.translatable(
                TuningLine.GENE_KEY,
                Component.translatable("gene.projectnublar." + name + ".full"),
                percent);
    }

    private static Component change(String from, String to, Component cause, long seconds) {
        return Component.translatable(
                DebugStick.CHANGE_KEY,
                Component.translatable("debug.projectnublar.activity." + from),
                Component.translatable("debug.projectnublar.activity." + to),
                cause,
                seconds);
    }

    private static Component cause(String gate) {
        return Component.translatable("debug.projectnublar.gate." + gate);
    }

    private static Component because(Component cause, Component subject) {
        return Component.translatable(DebugStick.SUBJECT_KEY, cause, subject);
    }

    private static Component named(Entity subject) {
        return Component.translatable(
                Subject.ENTITY_KEY, subject.getType().getDescription(), subject.getId());
    }

    private static Component named(GameTestHelper helper, Block block, BlockPos pos) {
        return Component.translatable(
                Subject.BLOCK_KEY, block.getName(), helper.absolutePos(pos).toShortString());
    }

    /** A creative player who uses the stick on one animal. */
    private static final class Stick {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final ServerPlayer player;

        Stick(GameTestHelper helper, Dinosaur animal) {
            this.helper = helper;
            this.animal = animal;
            this.player =
                    DebugToolGameTests.player(
                            helper, GameType.CREATIVE, PermissionSet.NO_PERMISSIONS);
        }

        /** Uses the stick. This is the one line that it shows above the hotbar. */
        void assertLineAboveTheHotbar(Component expected) {
            int before = DebugToolGameTests.messages(this.player, true).size();
            DebugToolGameTests.useStick(this.player, this.animal);
            List<Component> lines = DebugToolGameTests.messages(this.player, true);
            this.helper.assertValueEqual(lines.size(), before + 1, "the lines above the hotbar");
            this.assertLine(lines.getLast(), expected);
        }

        /** Uses the stick. This is its one line on the last change of the activity. */
        void assertChangeLine(Component expected) {
            int before = DebugToolGameTests.messages(this.player, false).size();
            DebugToolGameTests.useStick(this.player, this.animal);
            List<Component> chat = DebugToolGameTests.messages(this.player, false);
            List<Component> lines =
                    chat.subList(before, chat.size()).stream()
                            .filter(Stick::isOnTheChange)
                            .toList();
            this.helper.assertValueEqual(lines.size(), 1, "the lines on the last change");
            this.assertLine(lines.getFirst(), expected);
        }

        /** A server has no texts, so the message has the keys and all their arguments. */
        private void assertLine(Component line, Component expected) {
            this.helper.assertTrue(
                    line.equals(expected), "the line is " + line + " and not " + expected);
        }

        private static boolean isOnTheChange(Component line) {
            return line.getContents() instanceof TranslatableContents text
                    && (text.getKey().equals(DebugStick.CHANGE_KEY)
                            || text.getKey().equals(DebugStick.NO_CHANGE_KEY));
        }

        /** The line names these two and this cause, and the seconds since the change. */
        void assertChange(String from, String to, Component cause) {
            RungChange last = this.animal.lastChange();
            this.helper.assertTrue(last != null, "no change is kept");
            long seconds = (this.helper.getLevel().getGameTime() - last.gameTime()) / 20;
            this.assertChangeLine(change(from, to, cause, seconds));
        }
    }
}
