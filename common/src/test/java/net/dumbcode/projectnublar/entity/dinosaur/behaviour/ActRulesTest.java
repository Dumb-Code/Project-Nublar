package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.animation.Act;
import net.dumbcode.projectnublar.api.animation.Act.Side;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.entity.dinosaur.animation.ActClips;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.ActFacts.Event;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.ActFacts.Somebody;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.ActRules.LookPurpose;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.ActRules.Mood;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.ActRules.Pick;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/**
 * Which act a standing dinosaur picks, and why. Every draw is steered and counted. Each animal has
 * its next look for danger far away, but in the tests of that look.
 */
class ActRulesTest {
    /** How long each act of the made-up model lasts. */
    private static final int ACT_TICKS = 40;

    private static final long FAR = 1_000_000_000;

    /** A draw that passes each chance above 0, and one that fails each. */
    private static final double PASS = 0;

    private static final double FAIL = 0.999;

    private static final List<String> SPECIES =
            List.of(
                    "brachiosaurus",
                    "dilophosaurus",
                    "gallimimus",
                    "parasaurolophus",
                    "triceratops",
                    "tyrannosaurus_rex",
                    "velociraptor");

    private static final Pick NEED_LEFT = new Pick(Act.LOOK_LEFT, Side.LEFT, LookPurpose.NEED);
    private static final Pick NEED_RIGHT = new Pick(Act.LOOK_RIGHT, Side.RIGHT, LookPurpose.NEED);
    private static final Pick SEE_LEFT = new Pick(Act.LOOK_LEFT, Side.LEFT, LookPurpose.SOMEBODY);
    private static final Pick SEE_RIGHT =
            new Pick(Act.LOOK_RIGHT, Side.RIGHT, LookPurpose.SOMEBODY);

    // Reasons, draws and the fit.

    @Test
    void withNoReasonItStandsAndBreathes() {
        Scene scene = new Scene("tyrannosaurus_rex");
        for (int tick = 0; tick < 300; tick++) {
            assertNull(scene.ask());
            scene.now++;
        }
        assertEquals(0, scene.random.draws);
        assertEquals(0, scene.random.otherDraws);

        scene.event(Event.DRINK_OVER);
        assertEquals(act(Act.SHAKE_HEAD), scene.ask(), "with a reason it acts");
    }

    @Test
    void somebodyWinsOverANeedAndANeedOverTheRest() {
        Scene searching = new Scene("tyrannosaurus_rex");
        searching.mood = Mood.SEARCHING;
        searching.event(Event.DRINK_OVER);
        searching.somebody = new Person().lookDue();
        assertEquals(SEE_LEFT, searching.play());
        assertEquals(NEED_LEFT, searching.play());

        Scene calm = new Scene("tyrannosaurus_rex");
        calm.event(Event.DRINK_OVER);
        calm.somebody = new Person().lookDue();
        assertEquals(SEE_LEFT, calm.play());
        assertEquals(act(Act.SHAKE_HEAD), calm.play(), "a calm animal has no need");
    }

    @Test
    void aFailedDrawIsNotDrawnAgain() {
        List<Consumer<Scene>> reasons =
                List.of(
                        scene -> scene.somebody = new Person().lookDue(),
                        scene -> scene.event(Event.DRINK_OVER),
                        // The Triceratops has one relaxed act, and no sneeze.
                        scene -> {
                            scene.habits = habits("triceratops");
                            scene.stopBegan = scene.now - 400;
                            scene.eatsPlants = true;
                            scene.isAtPlants = true;
                            scene.lacks(Act.SECOND_POSE, Act.SCRATCH);
                        },
                        scene -> scene.memory.ended(act(Act.SNIFF_GROUND)));
        for (int i = 0; i < reasons.size(); i++) {
            Scene failing = new Scene("tyrannosaurus_rex");
            // The stop has to be known before an act of it can end.
            assertNull(failing.ask());
            reasons.get(i).accept(failing);
            failing.random.always = PASS;
            failing.random.next.add(FAIL);
            for (int asks = 0; asks < 10; asks++) {
                assertNull(failing.ask(), "reason " + i);
                failing.now++;
            }
            assertEquals(1, failing.random.draws, "reason " + i);

            Scene passing = new Scene("tyrannosaurus_rex");
            assertNull(passing.ask());
            reasons.get(i).accept(passing);
            assertNotNull(passing.ask(), "reason " + i);
        }
    }

    @Test
    void anActThatDoesNotFitIntoTheStandIsNotStartedAndNotDrawn() {
        Scene scene = new Scene("dilophosaurus");
        scene.lacks(Act.SNIFF_GROUND, Act.SECOND_POSE);
        scene.lengths.put(Act.SCRATCH, 100);
        scene.stopBegan = scene.now - 600;
        scene.leftTicks = 80;
        assertNull(scene.ask());
        assertEquals(0, scene.random.draws);

        scene.leftTicks = 100;
        assertEquals(act(Act.SCRATCH), scene.ask());
        assertEquals(1, scene.random.draws);
    }

    @Test
    void aNeedLookStartsAlsoWhenItDoesNotFit() {
        for (Mood mood : new Mood[] {Mood.SEARCHING, Mood.SEARCHING_URGENT}) {
            Scene scene = new Scene("triceratops");
            scene.mood = mood;
            scene.event(Event.URGENT_STOP);
            scene.leftTicks = ACT_TICKS - 1;
            assertEquals(NEED_LEFT, scene.ask(), mood.name());
        }
        Scene calm = new Scene("triceratops");
        calm.somebody = new Person().lookDue();
        calm.leftTicks = ACT_TICKS - 1;
        assertNull(calm.ask(), "a look at somebody has to fit");
    }

    @Test
    void anActThatTheModelLacksIsSkippedWithNoDraw() {
        Scene lacking = new Scene("tyrannosaurus_rex");
        lacking.event(Event.DRINK_OVER);
        lacking.memory.keep(Event.GOT_UP, lacking.now);
        lacking.lacks(Act.SHAKE_HEAD);
        assertEquals(act(Act.SHAKE_BODY), lacking.ask(), "the next rule is tried");
        assertEquals(1, lacking.random.draws);

        Scene whole = new Scene("tyrannosaurus_rex");
        whole.event(Event.DRINK_OVER);
        whole.memory.keep(Event.GOT_UP, whole.now);
        assertEquals(act(Act.SHAKE_HEAD), whole.ask());
    }

    @Test
    void theSameActIsNotPickedTwiceInARowWhileAnotherHasAReason() {
        Scene scene = new Scene("tyrannosaurus_rex");
        scene.event(Event.DRINK_OVER);
        assertEquals(act(Act.SHAKE_HEAD), scene.play());
        scene.memory.keep(Event.MEAL_OVER, scene.now);
        scene.memory.keep(Event.GOT_UP, scene.now);
        assertEquals(act(Act.SHAKE_BODY), scene.play());
        assertEquals(act(Act.SHAKE_HEAD), scene.play(), "its reason was kept");

        // The control: with no act before it the head shake comes first.
        Scene fresh = new Scene("tyrannosaurus_rex");
        fresh.memory.keep(Event.MEAL_OVER, fresh.now);
        fresh.memory.keep(Event.GOT_UP, fresh.now);
        assertEquals(act(Act.SHAKE_HEAD), fresh.play());

        Scene looking = new Scene("tyrannosaurus_rex");
        looking.somebody = new Person().lookDue();
        assertEquals(SEE_LEFT, looking.play());
        looking.now += 400;
        looking.somebody.lookDueAt = looking.now;
        assertEquals(SEE_LEFT, looking.play(), "with no other reason it looks there again");
    }

    // Somebody near.

    @Test
    void aLookGoesToTheSideOfTheSomebodyWithItsChanceTimesTheAttention() {
        for (Pick look : new Pick[] {SEE_LEFT, SEE_RIGHT}) {
            Supplier<Scene> scenes =
                    () -> {
                        Scene scene = new Scene("tyrannosaurus_rex");
                        scene.somebody = new Person().lookDue();
                        scene.somebody.side = look.side();
                        scene.somebody.attention = 0.5;
                        return scene;
                    };
            assertEquals(look, scenes.get().ask());
            assertEquals(375, picksOfAThousandValues(scenes));
        }
    }

    @Test
    void theSniffForANewSomebodyWaitsForTheLookAtThemAndThenGetsItsOneDraw() {
        Scene scene = new Scene("tyrannosaurus_rex");
        scene.somebody = new Person().lookDue().isNew();
        assertEquals(SEE_LEFT, scene.play());
        assertEquals(1, scene.random.draws);

        scene.random.next.add(FAIL);
        assertNull(scene.play());
        assertNull(scene.play());
        assertEquals(2, scene.random.draws, "one draw for the sniff");
        assertEquals(10_000, scene.memory.lookDrawnAt(7));
        assertEquals(-1, scene.memory.lookDrawnAt(8), "nobody that it knows");

        Scene passing = new Scene("tyrannosaurus_rex");
        passing.somebody = new Person().lookDue().isNew();
        assertEquals(SEE_LEFT, passing.play());
        assertEquals(act(Act.SNIFF_AIR), passing.play());
    }

    @Test
    void isDroppedWhenTheyLeft() {
        Scene scene = new Scene("tyrannosaurus_rex");
        scene.somebody = new Person().lookDue().isNew();
        assertEquals(SEE_LEFT, scene.play());
        scene.lacks(Act.TWO_LEGS);
        scene.somebody.distance = 17;
        assertNull(scene.play(), "out of the 16 blocks of a sniff");
        scene.somebody = null;
        assertNull(scene.play());
        assertEquals(1, scene.random.draws);
    }

    @Test
    void theClawTapNeedsAHungryRaptorOrSomebodyInside6Blocks() {
        Scene scene = new Scene("velociraptor");
        scene.somebody = new Person();
        scene.somebody.watched = 100;
        assertNull(scene.ask(), "fed, and somebody at 10 blocks");
        assertEquals(0, scene.random.draws);

        scene.somebody.isInside = true;
        assertEquals(act(Act.CLAW_TAP), scene.play());
        scene.now += 359;
        assertNull(scene.ask(), "399 ticks after the last draw");
        scene.now++;
        assertEquals(act(Act.CLAW_TAP), scene.ask());

        Scene hungry = new Scene("velociraptor");
        hungry.isHungry = true;
        hungry.somebody = new Person();
        hungry.somebody.watched = 99;
        assertNull(hungry.ask(), "not watched for long enough");
        hungry.somebody.watched = 100;
        assertEquals(act(Act.CLAW_TAP), hungry.ask());
    }

    @Test
    void thePeekComesOnlyForOneLostBehindCover() {
        Scene scene = new Scene("velociraptor");
        scene.somebody = new Person();
        assertNull(scene.ask());
        assertEquals(0, scene.random.draws);

        scene.somebody.lostAt = scene.now;
        assertEquals(new Pick(Act.PEEK_LEFT, Side.LEFT, LookPurpose.SOMEBODY), scene.play());
        scene.somebody.side = Side.RIGHT;
        assertNull(scene.play(), "one peek for one loss");
        scene.somebody.lostAt = scene.now;
        assertEquals(new Pick(Act.PEEK_RIGHT, Side.RIGHT, LookPurpose.SOMEBODY), scene.play());
    }

    @Test
    void twoLegsOnlyFrom12To24Blocks() {
        Map<Double, Boolean> rises = Map.of(11.9, false, 12.0, true, 24.0, true, 24.1, false);
        rises.forEach((distance, isPicked) -> {
            Scene scene = new Scene("parasaurolophus");
            scene.lacks(Act.SNIFF_AIR);
            scene.somebody = new Person().isNew();
            scene.somebody.distance = distance;
            Pick pick = scene.ask();
            assertEquals(isPicked, pick != null, distance + " blocks");
            assertEquals(isPicked ? 1 : 0, scene.random.draws);
        });
    }

    @Test
    void theHeadTiltNeedsSomebodyWhoStandsStill() {
        Scene scene = new Scene("dilophosaurus");
        scene.lacks(Act.SNIFF_AIR);
        scene.somebody = new Person().isNew();
        scene.somebody.distance = 8;
        assertNull(scene.ask(), "one that walks");
        assertEquals(0, scene.random.draws);

        scene.somebody.standsStill = true;
        scene.somebody.distance = 8.1;
        assertNull(scene.ask(), "too far");
        scene.somebody.distance = 8;
        assertEquals(act(Act.HEAD_TILT), scene.play());
        assertNull(scene.play(), "once for one meeting");

        scene.somebody.isNew = false;
        scene.somebody.arrivedAt = scene.now;
        scene.somebody.notSeen = 2_399;
        assertNull(scene.ask(), "known, and seen a while ago");
        scene.somebody.notSeen = 2_400;
        assertEquals(act(Act.HEAD_TILT), scene.ask());
    }

    @Test
    void aMemberOfItsOwnGroupGetsOnlyALookOrAGreet() {
        Map<Act, Consumer<Person>> reasons = new EnumMap<>(Act.class);
        reasons.put(Act.SNORT, person -> person.snortDueAt = 1);
        reasons.put(
                Act.CLAW_TAP,
                person -> {
                    person.watched = 100;
                    person.isInside = true;
                });
        reasons.put(Act.PEEK_LEFT, person -> person.lostAt = 1);
        reasons.put(
                Act.HEAD_TILT,
                person -> {
                    person.notSeen = 2_400;
                    person.standsStill = true;
                    person.distance = 5;
                });
        reasons.put(
                Act.TWO_LEGS,
                person -> {
                    person.isNew();
                    person.distance = 20;
                });
        reasons.put(Act.SNIFF_AIR, Person::isNew);
        reasons.forEach((act, reason) -> {
            Scene own = withAllChances(reason);
            own.somebody.isOwnGroup = true;
            assertNull(own.ask(), act.name());
            assertEquals(0, own.random.draws, act.name());

            assertEquals(act, actOf(withAllChances(reason).ask()), "a stranger");
        });

        for (boolean isOwnGroup : new boolean[] {true, false}) {
            Scene searching = searchingWithNoSniff("velociraptor");
            searching.isHungry = true;
            searching.somebody = new Person();
            searching.somebody.watched = 100;
            searching.somebody.isOwnGroup = isOwnGroup;
            assertEquals(isOwnGroup ? NEED_LEFT : act(Act.CLAW_TAP), searching.ask());
        }

        Scene look = withAllChances(Person::lookDue);
        look.somebody.isOwnGroup = true;
        assertEquals(SEE_LEFT, look.ask());
        Scene greet = withAllChances(person -> person.greetDueAt = 1);
        greet.somebody.isOwnGroup = true;
        assertEquals(act(Act.GREET), greet.ask());
    }

    @Test
    void itRemembersEightSomebodiesAndTheNinthTakesThePlaceOfTheOldest() {
        Scene scene = new Scene("tyrannosaurus_rex");
        scene.random.always = FAIL;
        scene.somebody = new Person().lookDue();
        for (int id = 1; id <= 8; id++) {
            scene.somebody.id = id;
            assertNull(scene.ask());
            scene.now++;
        }
        scene.somebody.id = 1;
        assertNull(scene.ask());
        assertEquals(8, scene.random.draws, "one for each, and none again for the first");

        scene.now++;
        scene.somebody.id = 9;
        assertNull(scene.ask());
        assertEquals(9, scene.random.draws);
        scene.now++;
        scene.somebody.id = 1;
        assertNull(scene.ask());
        assertEquals(9, scene.random.draws, "the first was near a moment ago");
        scene.somebody.id = 2;
        assertNull(scene.ask());
        assertEquals(10, scene.random.draws, "the second was the oldest");
    }

    // A search.

    @Test
    void inAStopOfAnUrgentSearchNobodyGetsAnAct() {
        Scene urgent = new Scene("tyrannosaurus_rex");
        urgent.mood = Mood.SEARCHING_URGENT;
        urgent.event(Event.URGENT_STOP);
        urgent.somebody = new Person().lookDue().isNew();
        assertEquals(NEED_LEFT, urgent.play());
        for (int i = 0; i < 5; i++) {
            assertNull(urgent.play());
        }
        assertEquals(0, urgent.random.draws);

        Scene notUrgent = new Scene("tyrannosaurus_rex");
        notUrgent.mood = Mood.SEARCHING;
        notUrgent.somebody = new Person().lookDue().isNew();
        assertEquals(SEE_LEFT, notUrgent.play());
    }

    @Test
    void inAStopOfASearchThatIsNotUrgentSomebodyGetsOneActAndThenTheTwoNeedLooksCome() {
        Scene passing = searchingWithNoSniff("tyrannosaurus_rex");
        passing.somebody = new Person().lookDue();
        assertEquals(SEE_LEFT, passing.play());
        passing.somebody.lookDueAt = passing.now;
        assertEquals(List.of(NEED_LEFT, NEED_RIGHT), passing.playAll());
        assertEquals(1, passing.random.draws, "no draw for the second look");
        passing.stopBegan = passing.now;
        assertEquals(List.of(SEE_LEFT, NEED_LEFT, NEED_RIGHT), passing.playAll(), "the next stop");

        Scene failing = searchingWithNoSniff("tyrannosaurus_rex");
        failing.somebody = new Person().lookDue();
        failing.random.next.add(FAIL);
        assertEquals(List.of(NEED_LEFT, NEED_RIGHT), failing.playAll());
        assertEquals(1, failing.random.draws);

        Scene late = searchingWithNoSniff("tyrannosaurus_rex");
        late.somebody = new Person();
        assertEquals(NEED_LEFT, late.play());
        late.somebody.lookDueAt = late.now;
        assertEquals(NEED_RIGHT, late.play(), "never between the two");
        assertEquals(List.of(SEE_LEFT), late.playAll());
    }

    @Test
    void inASearchOnlyALookASniffOrTheClawTapOfAHungryRaptorIsPickedForSomebody() {
        Map<Act, Supplier<Scene>> refused = new EnumMap<>(Act.class);
        refused.put(
                Act.SNORT,
                () -> {
                    Scene scene = searchingWithNoSniff("tyrannosaurus_rex");
                    scene.somebody = new Person();
                    scene.somebody.isInside = true;
                    scene.somebody.snortDueAt = scene.now;
                    return scene;
                });
        refused.put(
                Act.HEAD_TILT,
                () -> {
                    Scene scene = searchingWithNoSniff("dilophosaurus");
                    scene.somebody = new Person().isNew();
                    scene.somebody.distance = 6;
                    scene.somebody.standsStill = true;
                    return scene;
                });
        refused.put(
                Act.TWO_LEGS,
                () -> {
                    Scene scene = searchingWithNoSniff("parasaurolophus");
                    scene.somebody = new Person().isNew();
                    scene.somebody.distance = 20;
                    return scene;
                });
        refused.put(
                Act.PEEK_LEFT,
                () -> {
                    Scene scene = searchingWithNoSniff("velociraptor");
                    scene.somebody = new Person();
                    scene.somebody.lostAt = scene.now;
                    return scene;
                });
        refused.forEach((act, scenes) -> {
            Scene searching = scenes.get();
            assertEquals(List.of(NEED_LEFT, NEED_RIGHT), searching.playAll(), act.name());
            assertEquals(0, searching.random.draws, act.name());

            Scene calm = scenes.get();
            calm.mood = Mood.CALM;
            assertEquals(act, actOf(calm.ask()), "calm");
        });

        Scene tapping = searchingWithNoSniff("velociraptor");
        tapping.isHungry = true;
        tapping.somebody = new Person().lookDue();
        tapping.somebody.watched = 100;
        assertEquals(List.of(act(Act.CLAW_TAP), NEED_LEFT, NEED_RIGHT), tapping.playAll());

        Scene thirsty = searchingWithNoSniff("velociraptor");
        thirsty.somebody = new Person();
        thirsty.somebody.watched = 100;
        thirsty.somebody.isInside = true;
        assertEquals(List.of(NEED_LEFT, NEED_RIGHT), thirsty.playAll(), "not hungry");

        Scene sniffing = searchingWithNoSniff("velociraptor");
        sniffing.lengths.put(Act.SNIFF_AIR, ACT_TICKS);
        sniffing.somebody = new Person().isNew();
        assertEquals(act(Act.SNIFF_AIR), sniffing.play());
    }

    @Test
    void aSearchingAnimalLooksBothWaysThenSniffsAndNeverYawnsOrScratches() {
        Supplier<Scene> scenes =
                () -> {
                    Scene scene = new Scene("velociraptor");
                    scene.isHungry = true;
                    scene.eatsMeat = true;
                    scene.isTired = true;
                    scene.stopBegan = scene.now - 600;
                    return scene;
                };
        Scene searching = scenes.get();
        searching.mood = Mood.SEARCHING;
        assertEquals(
                List.of(NEED_LEFT, NEED_RIGHT, act(Act.SNIFF_AIR), act(Act.SNIFF_GROUND)),
                searching.playAll());
        searching.stopBegan = searching.now;
        assertEquals(4, searching.playAll().size(), "the same again in the next stop");

        Scene otherSide = scenes.get();
        otherSide.mood = Mood.SEARCHING;
        otherSide.random.startsLeft = false;
        otherSide.leftTicks = ACT_TICKS - 1;
        assertEquals(List.of(NEED_RIGHT, NEED_LEFT), otherSide.playAll(), "the sniffs have to fit");

        Scene fed = scenes.get();
        fed.mood = Mood.SEARCHING;
        fed.isHungry = false;
        assertEquals(List.of(NEED_LEFT, NEED_RIGHT, act(Act.SNIFF_AIR)), fed.playAll());

        assertEquals(List.of(act(Act.YAWN), act(Act.SCRATCH)), scenes.get().playAll(), "calm");
    }

    @Test
    void anUrgentSearchLooksToOneSidePerStopAndTheNextStopToTheOther() {
        Scene scene = new Scene("tyrannosaurus_rex");
        scene.mood = Mood.SEARCHING_URGENT;
        scene.isHungry = true;
        scene.eatsMeat = true;
        scene.leftTicks = 400;
        List<Pick> picks = new ArrayList<>();
        for (int stop = 0; stop < 6; stop++) {
            scene.now += 100;
            scene.stopBegan = scene.now;
            scene.event(Event.URGENT_STOP);
            picks.addAll(scene.playAll());
        }
        assertEquals(
                List.of(NEED_LEFT, NEED_RIGHT, NEED_LEFT, NEED_RIGHT, NEED_LEFT, NEED_RIGHT),
                picks);
        assertEquals(0, scene.random.draws);
        assertEquals(1, scene.random.otherDraws, "the first side");
    }

    @Test
    void anUrgentLookThatWasCutIsTakenAgainToTheSameSide() {
        for (boolean isCut : new boolean[] {true, false}) {
            Scene scene = new Scene("tyrannosaurus_rex");
            scene.mood = Mood.SEARCHING_URGENT;
            scene.event(Event.URGENT_STOP);
            Pick first = scene.ask();
            assertEquals(NEED_LEFT, first);
            if (!isCut) {
                scene.memory.ended(first);
            }
            scene.now += 200;
            scene.stopBegan = scene.now;
            scene.event(Event.URGENT_STOP);
            assertEquals(isCut ? NEED_LEFT : NEED_RIGHT, scene.ask());
        }
    }

    // The rest.

    @Test
    void theLookAfterAStartleWaitsUntilTheDangerIsGone() {
        Scene scene = new Scene("tyrannosaurus_rex");
        long clipEnd = scene.now;
        for (; scene.now < clipEnd + 60; scene.now++) {
            assertNull(scene.ask());
        }
        assertEquals(0, scene.random.draws);
        scene.event = Event.STARTLE_OVER;
        scene.eventAt = clipEnd;
        assertEquals(new Pick(Act.LOOK_AROUND, Side.BOTH, LookPurpose.SOMEBODY), scene.play());
        assertNull(scene.play());
        assertEquals(1, scene.random.draws);

        for (int late : new int[] {300, 301}) {
            Scene waiting = new Scene("tyrannosaurus_rex");
            waiting.event = Event.STARTLE_OVER;
            waiting.eventAt = waiting.now;
            waiting.now += late;
            waiting.stopBegan = waiting.now;
            assertEquals(late == 300, waiting.ask() != null, late + " ticks later");
            assertEquals(late == 300 ? 1 : 0, waiting.random.draws);
        }
    }

    @Test
    void aLookAroundOfTwoClipsIsOneDrawAndStartsOnlyWhenBothClipsFit() {
        Scene scene = new Scene("gallimimus");
        scene.playsAs("gallimimus");
        scene.event(Event.STARTLE_OVER);
        scene.leftTicks = 105;
        assertNull(scene.ask(), "one of the two would fit");
        assertEquals(0, scene.random.draws);

        scene.leftTicks = 106;
        assertEquals(Act.LOOK_AROUND, actOf(scene.play()));
        assertNull(scene.play());
        assertEquals(1, scene.random.draws);
    }

    @Test
    void aSneezeFollowsOnlyAGroundSniffOneTimeInEight() {
        for (Act before : new Act[] {Act.SNIFF_GROUND, Act.SNIFF_AIR}) {
            int sneezes =
                    picksOfAThousandValues(() -> {
                        Scene scene = new Scene("tyrannosaurus_rex");
                        assertNull(scene.ask());
                        scene.memory.ended(act(before));
                        return scene;
                    });
            assertEquals(before == Act.SNIFF_GROUND ? 125 : 0, sneezes, "after " + before);
        }
        Scene nextStop = new Scene("tyrannosaurus_rex");
        assertNull(nextStop.ask());
        nextStop.memory.ended(act(Act.SNIFF_GROUND));
        nextStop.now++;
        nextStop.stopBegan = nextStop.now;
        assertNull(nextStop.ask(), "the sniff of an earlier stop");
    }

    @Test
    void theHeadShakesAfterADrinkOneTimeInThree() {
        for (Event event : new Event[] {Event.DRINK_OVER, Event.MEAL_OVER}) {
            Supplier<Scene> scenes =
                    () -> {
                        Scene scene = new Scene("tyrannosaurus_rex");
                        scene.event(event);
                        return scene;
                    };
            assertEquals(act(Act.SHAKE_HEAD), scenes.get().ask());
            assertEquals(330, picksOfAThousandValues(scenes));
        }
    }

    @Test
    void afterASwimTheBodyShakeComesThreeTimesInFour() {
        Supplier<Scene> scenes =
                () -> {
                    Scene scene = new Scene("tyrannosaurus_rex");
                    scene.event(Event.WET_SHAKE_DUE);
                    return scene;
                };
        assertEquals(act(Act.SHAKE_BODY), scenes.get().ask());
        assertEquals(750, picksOfAThousandValues(scenes));

        Scene scene = scenes.get();
        scene.random.next.add(FAIL);
        assertNull(scene.ask());
        assertNull(scene.ask());
        assertEquals(1, scene.random.draws);
        scene.now += 500;
        scene.event(Event.WET_SHAKE_DUE);
        assertEquals(act(Act.SHAKE_BODY), scene.ask(), "another time in the water");
    }

    @Test
    void inRainTheHeadShakeHasOneDrawIn1200Ticks() {
        Scene scene = new Scene("tyrannosaurus_rex");
        assertNull(scene.ask(), "dry");
        scene.isInRain = true;
        scene.random.next.add(FAIL);
        assertNull(scene.ask());
        scene.now += 1_199;
        scene.stopBegan = scene.now;
        assertNull(scene.ask());
        assertEquals(1, scene.random.draws);
        scene.now++;
        assertEquals(act(Act.SHAKE_HEAD), scene.ask());
    }

    @Test
    void aYawnComesOnlyNearBedAfterWakingOrBelowTheLine() {
        Scene scene = new Scene("tyrannosaurus_rex");
        scene.ticksToBed = 2_401;
        scene.ticksSinceUp = 600;
        assertNull(scene.ask());
        assertEquals(0, scene.random.draws);

        // The drawn moment lies 1,000 ticks before bed.
        scene.random.nextInts.add(999);
        scene.ticksToBed = 1_001;
        assertNull(scene.ask());
        scene.now++;
        scene.ticksToBed = 1_000;
        assertEquals(act(Act.YAWN), scene.play());

        Scene awake = new Scene("tyrannosaurus_rex");
        awake.ticksSinceUp = 599;
        assertEquals(act(Act.YAWN), awake.play());

        Scene tired = new Scene("tyrannosaurus_rex");
        tired.isTired = true;
        assertEquals(act(Act.YAWN), tired.play());
    }

    @Test
    void eachOfTheThreeMomentsGivesOneDrawAndAFailedOneGivesNoYawn() {
        Scene scene = new Scene("tyrannosaurus_rex");
        int yawns = 0;
        for (int evening = 0; evening < 1_000; evening++) {
            scene.now = 24_000L * (evening + 1);
            scene.stopBegan = scene.now;
            scene.random.always = evening / 1_000.0;
            scene.random.nextInts.add(1_199);
            int yawnsBefore = yawns;
            for (int ticksToBed = 2_400; ticksToBed > 0; ticksToBed -= 300) {
                scene.ticksToBed = ticksToBed;
                yawns += scene.play() == null ? 0 : 1;
                scene.now += 300 - ACT_TICKS;
                scene.stopBegan = scene.now;
            }
            assertTrue(yawns - yawnsBefore <= 1, "evening " + evening);
            assertEquals(evening + 1, scene.random.draws, "evening " + evening);
        }
        assertEquals(330, yawns);

        Scene other = new Scene("tyrannosaurus_rex");
        other.random.always = FAIL;
        other.ticksSinceUp = 0;
        for (int asks = 0; asks < 5; asks++) {
            assertNull(other.ask());
            other.now++;
            other.ticksSinceUp++;
        }
        assertEquals(1, other.random.draws, "after it got up");
        other.isTired = true;
        assertNull(other.ask());
        assertNull(other.ask());
        assertEquals(2, other.random.draws, "tired");
        other.isTired = false;
        assertNull(other.ask());
        other.isTired = true;
        assertNull(other.ask());
        assertEquals(3, other.random.draws, "tired once more");
    }

    @Test
    void neverForAnAnimalThatLiesOrIsInItsWindow() {
        Scene scene = new Scene("tyrannosaurus_rex");
        scene.isTired = true;
        scene.ticksSinceUp = 10;
        scene.isAbed = true;
        assertNull(scene.ask());
        assertEquals(0, scene.random.draws);

        scene.isAbed = false;
        assertEquals(act(Act.YAWN), scene.ask());
    }

    @Test
    void aScratchNeeds600TicksOfStandingAndKeepsItsDrawUntilThen() {
        Scene scene = new Scene("velociraptor");
        scene.eatsPlants = true;
        scene.isAtPlants = true;
        scene.random.always = FAIL;
        scene.now = scene.stopBegan + 399;
        assertNull(scene.ask());
        assertEquals(0, scene.random.draws, "before the relaxed time of 400");
        scene.now++;
        assertNull(scene.ask());
        assertEquals(2, scene.random.draws);

        scene.random.always = PASS;
        scene.now = scene.stopBegan + 599;
        assertNull(scene.ask());
        assertEquals(2, scene.random.draws);
        scene.now++;
        assertEquals(act(Act.SCRATCH), scene.ask());
        assertEquals(3, scene.random.draws);
    }

    @Test
    void aPlantEaterBesideAPlantOfItsDietSniffsTheGroundAsOneOnGrassDoes() {
        Scene scene = new Scene("triceratops");
        scene.stopBegan = scene.now - 400;
        scene.eatsPlants = true;
        scene.lacks(Act.SECOND_POSE, Act.SCRATCH);
        assertNull(scene.ask(), "on bare stone");
        assertEquals(0, scene.random.draws);

        scene.isAtPlants = true;
        scene.eatsPlants = false;
        assertNull(scene.ask(), "a meat eater");
        scene.eatsPlants = true;
        assertEquals(act(Act.SNIFF_GROUND), scene.ask());
    }

    @Test
    void aRelaxedActNeedsNobodyNear() {
        Scene scene = new Scene("brachiosaurus");
        scene.stopBegan = scene.now - 600;
        scene.somebody = new Person();
        assertNull(scene.ask());
        assertEquals(0, scene.random.draws);

        scene.somebody = null;
        assertNotNull(scene.ask());
    }

    @Test
    void
            overOneQuietStandOf1200TicksTheRelaxedActPlaysOnceEachPickWaitsForTheEndOfTheLastAndNoActPlaysTwiceInARow() {
        Scene scene = new Scene("brachiosaurus");
        scene.eatsPlants = true;
        scene.isAtPlants = true;
        // The second one comes due while the relaxed act plays, and waits for its end.
        Deque<Integer> checkLooks = new ArrayDeque<>(List.of(200, 410, 1_100));
        scene.memory.setNextCheckLook(scene.stopBegan + checkLooks.remove());
        List<Pick> picks = new ArrayList<>();
        List<Long> starts = new ArrayList<>();
        long end = scene.stopBegan + 1_200;
        while (scene.now < end) {
            scene.leftTicks = (int) (end - scene.now);
            Pick pick = scene.ask();
            if (pick == null) {
                scene.now++;
                continue;
            }
            picks.add(pick);
            starts.add(scene.now - scene.stopBegan);
            scene.now += ACT_TICKS;
            scene.memory.ended(pick);
            if (pick.purpose() == LookPurpose.SOMEBODY) {
                scene.memory.setNextCheckLook(
                        checkLooks.isEmpty() ? FAR : scene.stopBegan + checkLooks.remove());
            }
        }
        assertEquals(List.of(SEE_LEFT, act(Act.SECOND_POSE), SEE_RIGHT, SEE_LEFT), picks);
        assertEquals(List.of(200L, 400L, 440L, 1_100L), starts);
        for (int i = 1; i < picks.size(); i++) {
            assertNotEquals(picks.get(i - 1).act(), picks.get(i).act());
        }
    }

    @Test
    void whenAllThreeRelaxedDrawsFailTheStopHasNoRelaxedAct() {
        Scene scene = new Scene("brachiosaurus");
        scene.eatsPlants = true;
        scene.isAtPlants = true;
        scene.stopBegan = scene.now - 600;
        scene.random.next.addAll(List.of(FAIL, FAIL, FAIL));
        for (int tick = 0; tick < 1_000; tick++) {
            assertNull(scene.ask());
            assertEquals(3, scene.random.draws);
            scene.now++;
        }

        // The draws after the three would pass: the next stop has its act.
        scene.stopBegan = scene.now;
        scene.now += 600;
        assertNotNull(scene.ask());
    }

    // The look for danger.

    @Test
    void theTimeToTheNextCheckLookIsDrawnFromHalfToOneAndAHalfTimesTheInterval() {
        double relaxedGenes = 1;
        double stressedGenes =
                GeneTuning.of(
                                0,
                                new GeneTuning.Percents(0, -100, 0, 0, 0),
                                new GeneTuning.Spreads(0, 0, 0, 0, 0, 0, 0, 0),
                                0)
                        .checkFactor();
        double[] values = {0, 0.5, 0.999};
        assertCheckTimes("tyrannosaurus_rex", relaxedGenes, values, 300, 600, 899);
        assertCheckTimes("gallimimus", relaxedGenes, values, 150, 300, 449);
        assertCheckTimes("tyrannosaurus_rex", stressedGenes, values, 150, 300, 449);
        assertCheckTimes("gallimimus", stressedGenes, values, 75, 150, 224);
    }

    private static void assertCheckTimes(
            String species, double checkFactor, double[] values, int... ticks) {
        for (int i = 0; i < values.length; i++) {
            Scene scene = new Scene(species);
            scene.memory = new ActMemory();
            scene.checkFactor = checkFactor;
            scene.random.next.add(values[i]);
            assertNull(scene.ask(), "the first ask draws the time alone");
            assertEquals(scene.now + ticks[i], scene.memory.nextCheckLook(), species);

            scene.now += ticks[i] - 1;
            scene.stopBegan = scene.now;
            assertNull(scene.ask(), "one tick early");
            assertEquals(1, scene.random.draws);
            scene.now++;
            scene.random.next.add(values[i]);
            assertEquals(SEE_LEFT, scene.ask());
            assertEquals(scene.now + ticks[i], scene.memory.nextCheckLook(), species);
            assertEquals(2, scene.random.draws, "the look has no draw, its next time has one");
        }
    }

    @Test
    void aCheckLookThatDoesNotFitStaysDueAndTheSidesTakeTurnsByTheLooksThatEnded() {
        Scene scene = new Scene("tyrannosaurus_rex");
        scene.memory.setNextCheckLook(scene.now);
        scene.leftTicks = ACT_TICKS - 1;
        assertNull(scene.ask());
        scene.now += 50;
        scene.leftTicks = ACT_TICKS;
        assertEquals(SEE_LEFT, scene.ask(), "still due; this one is cut");

        scene.memory.setNextCheckLook(scene.now);
        assertEquals(SEE_LEFT, scene.play(), "a cut look has no turn");
        scene.memory.setNextCheckLook(scene.now);
        assertEquals(SEE_RIGHT, scene.play());
        scene.memory.setNextCheckLook(scene.now);
        assertEquals(SEE_LEFT, scene.play());
    }

    // The data.

    @Test
    void noSmallActHasAChanceOf1() {
        for (String species : SPECIES) {
            IdleHabits habits = habits(species);
            assertTrue(habits.looks().chance() < 1, species);
            assertTrue(habits.actChances().size() > 1, species);
            habits.actChances()
                    .forEach((act, chance) -> assertTrue(chance < 1, species + " " + act));
        }
        assertTrue(ActRules.WET_SHAKE_CHANCE < 1);
    }

    private static Pick act(Act act) {
        return new Pick(act, Side.BOTH, LookPurpose.NONE);
    }

    private static @Nullable Act actOf(@Nullable Pick pick) {
        return pick == null ? null : pick.act();
    }

    /** How many of the values 0.000 to 0.999, one for each scene, give an act. */
    private static int picksOfAThousandValues(Supplier<Scene> scenes) {
        int picks = 0;
        for (int i = 0; i < 1_000; i++) {
            Scene scene = scenes.get();
            scene.random.always = i / 1_000.0;
            picks += scene.ask() == null ? 0 : 1;
        }
        return picks;
    }

    /** A stop of a search of a model with no sniff, so each draw in it is for somebody. */
    private static Scene searchingWithNoSniff(String species) {
        Scene scene = new Scene(species);
        scene.mood = Mood.SEARCHING;
        scene.lacks(Act.SNIFF_AIR, Act.SNIFF_GROUND);
        return scene;
    }

    /** A calm animal of a made-up species that has every act, and somebody near it. */
    private static Scene withAllChances(Consumer<Person> reason) {
        Scene scene = new Scene("velociraptor");
        JsonObject json = json("velociraptor");
        JsonObject chances = json.getAsJsonObject("act_chances");
        for (Act act : Act.values()) {
            if (!act.key().isEmpty()) {
                chances.addProperty(act.key(), 0.5);
            }
        }
        scene.habits = parse(json);
        scene.somebody = new Person();
        reason.accept(scene.somebody);
        return scene;
    }

    private static IdleHabits habits(String species) {
        return parse(json(species));
    }

    private static IdleHabits parse(JsonObject idle) {
        return IdleHabits.CODEC.parse(JsonOps.INSTANCE, idle).getOrThrow();
    }

    /** The {@code behaviour.idle} object of a shipped species file. */
    private static JsonObject json(String species) {
        String path = "/data/projectnublar/species/" + species + ".json";
        try (InputStream stream = ActRulesTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject()
                    .getAsJsonObject("behaviour")
                    .getAsJsonObject("idle");
        } catch (IOException e) {
            throw new UncheckedIOException(path, e);
        }
    }

    /** One animal in its stand, which each test changes. */
    private static final class Scene {
        private final SteeredRandom random = new SteeredRandom();
        private final Map<Act, Integer> lengths = new EnumMap<>(Act.class);
        private ActMemory memory = new ActMemory();
        private IdleHabits habits;
        private long now = 10_000;
        private long stopBegan = now;
        private int leftTicks = ActFacts.NO_LIMIT;
        private Mood mood = Mood.CALM;
        private boolean isHungry;
        private boolean isTired;
        private boolean isAbed;
        private boolean eatsMeat;
        private boolean eatsPlants;
        private boolean isAtPlants;
        private boolean isInRain;
        private int ticksToBed = 10_000;
        private int ticksSinceUp = 5_000;
        private double checkFactor = 1;
        private Event event = Event.NONE;
        private long eventAt;
        private @Nullable Person somebody;

        Scene(String species) {
            this.habits = habits(species);
            this.memory.setNextCheckLook(FAR);
            for (Act act : Act.values()) {
                this.lengths.put(act, ACT_TICKS);
            }
        }

        void lacks(Act... acts) {
            for (Act act : acts) {
                this.lengths.put(act, 0);
            }
        }

        /** Takes the lengths of the shipped clips of a model. */
        void playsAs(String model) {
            for (Act act : Act.values()) {
                this.lengths.put(act, ActClips.ticks(Constants.modLoc(model), act));
            }
        }

        void event(Event happened) {
            this.event = happened;
            this.eventAt = this.now;
        }

        @Nullable
        Pick ask() {
            ActFacts facts =
                    new ActFacts(
                            this.now,
                            new ActFacts.Stand(
                                    (int) (this.now - this.stopBegan), this.leftTicks, this.mood),
                            new ActFacts.Body(
                                    this.isHungry,
                                    this.isTired,
                                    this.isAbed,
                                    this.eatsMeat,
                                    this.eatsPlants,
                                    this.isAtPlants,
                                    this.isInRain,
                                    this.ticksToBed,
                                    this.ticksSinceUp,
                                    this.checkFactor,
                                    8),
                            this.event,
                            this.eventAt,
                            this.somebody == null ? null : this.somebody.facts());
            return ActRules.next(facts, this.habits, this.lengths::get, this.memory, this.random);
        }

        /** Asks, and lets the act that it gets play to its end. */
        @Nullable
        Pick play() {
            Pick pick = this.ask();
            this.now += ACT_TICKS;
            if (pick != null) {
                this.memory.ended(pick);
            }
            return pick;
        }

        /** Lets one act after the other play until no more comes. */
        List<Pick> playAll() {
            List<Pick> picks = new ArrayList<>();
            for (Pick pick = this.play(); pick != null; pick = this.play()) {
                picks.add(pick);
                assertTrue(picks.size() < 20, "no end: " + picks);
            }
            return picks;
        }
    }

    /** Somebody who walks 10 blocks to the left and is known for a while. */
    private static final class Person {
        private int id = 7;
        private boolean isOwnGroup;
        private Side side = Side.LEFT;
        private double distance = 10;
        private boolean isNew;
        private long arrivedAt = 9_000;
        private int notSeen;
        private boolean standsStill;
        private int watched;
        private boolean isInside;
        private double attention = 1;
        private long lookDueAt = ActFacts.NOT_DUE;
        private long snortDueAt = ActFacts.NOT_DUE;
        private long greetDueAt = ActFacts.NOT_DUE;
        private long lostAt = ActFacts.NOT_DUE;

        Person lookDue() {
            this.lookDueAt = 9_500;
            return this;
        }

        Person isNew() {
            this.isNew = true;
            return this;
        }

        Somebody facts() {
            return new Somebody(
                    this.id,
                    this.isOwnGroup,
                    this.side,
                    this.distance,
                    this.isNew,
                    this.arrivedAt,
                    this.notSeen,
                    this.standsStill,
                    this.watched,
                    this.isInside,
                    this.attention,
                    this.lookDueAt,
                    this.snortDueAt,
                    this.greetDueAt,
                    this.lostAt);
        }
    }

    /**
     * Gives the values that a test sets. {@link #draws} counts the draws of a chance and of the
     * time of a check look, which are all draws of a double; {@link #otherDraws} the rest.
     */
    private static final class SteeredRandom implements RandomSource {
        private final Deque<Double> next = new ArrayDeque<>();
        private final Deque<Integer> nextInts = new ArrayDeque<>();

        /** The value of each draw of a double after those in {@link #next}. */
        private double always = PASS;

        private boolean startsLeft = true;
        private int draws;
        private int otherDraws;

        @Override
        public double nextDouble() {
            this.draws++;
            return this.next.isEmpty() ? this.always : this.next.remove();
        }

        @Override
        public int nextInt(int bound) {
            this.otherDraws++;
            return this.nextInts.isEmpty() ? 0 : this.nextInts.remove();
        }

        @Override
        public boolean nextBoolean() {
            this.otherDraws++;
            return this.startsLeft;
        }

        @Override
        public RandomSource fork() {
            throw new UnsupportedOperationException();
        }

        @Override
        public PositionalRandomFactory forkPositional() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void setSeed(long seed) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int nextInt() {
            throw new UnsupportedOperationException();
        }

        @Override
        public long nextLong() {
            throw new UnsupportedOperationException();
        }

        @Override
        public float nextFloat() {
            throw new UnsupportedOperationException();
        }

        @Override
        public double nextGaussian() {
            throw new UnsupportedOperationException();
        }
    }
}
