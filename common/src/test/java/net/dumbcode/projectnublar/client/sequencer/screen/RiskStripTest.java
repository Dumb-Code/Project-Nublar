package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.GenomeRisk;
import net.dumbcode.projectnublar.api.dinosaur.Risk;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.RiskCoefficients;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The risk strip of the Edit tab and the risk line of the Synthesis tab (F1.5 Task 18): the bar's
 * fill, and texts that hold chances only and never name a behaviour.
 */
class RiskStripTest {
    private static final int BAR = 28;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theBarIsEmptyAtZeroPartFilledAtThirteenAndFullAtOneHundredPercent() {
        assertEquals(0, RiskStrip.fillWidth(0.0, BAR));
        assertEquals(12, RiskStrip.fillWidth(0.13, BAR), "the mock-up's bar is full at 30%");
        assertEquals(BAR, RiskStrip.fillWidth(1.0, BAR));
        assertEquals(BAR, RiskStrip.fillWidth(0.30, BAR));
    }

    @Test
    void theTextsHoldNumbersOnly() {
        Risk risk = new Risk(0.13, 0.03, 0.2);

        assertEquals(Component.literal("13%"), RiskStrip.percentText(risk.failureChance()));
        assertEquals(Component.literal("3%"), RiskStrip.percentText(risk.abnormalChance()));
        DinoData male = new DinoData().withGenderChoice(GenderChoice.MALE, true);
        List<Component> summary = RiskStrip.summary(risk, male, EditGates.DEFAULTS);
        List<Component> texts = new ArrayList<>(summary);
        texts.add(RiskStrip.tradeOffText(risk, RiskCoefficients.DEFAULTS));
        texts.add(RiskStrip.narration(risk));
        assertEquals(
                Component.translatable(RiskStrip.TRADE_OFF_KEY, 20, 10),
                RiskStrip.tradeOffText(risk, RiskCoefficients.DEFAULTS));
        assertEquals(
                List.of(
                        Component.translatable(
                                RiskStrip.SUMMARY_KEY,
                                13,
                                Component.translatable(RiskStrip.GENDER_KEY + "male"))),
                summary);
        for (Component text : texts) {
            assertNamesNoBehaviour(text);
        }
    }

    /**
     * The Synthesis tab says that a Male is not sure, with the words of the gene control: "Risk
     * 13%" and under it "Male, 30% random" (D906). Random and a sure Male stay on the one line.
     */
    @Test
    void theSynthesisLineSaysThatAPickIsNotSure() {
        Risk risk = new Risk(0.13, 0.03, 0.2);
        DinoData unsure = new DinoData().withGenderChoice(GenderChoice.MALE, false);

        List<Component> lines = RiskStrip.summary(risk, unsure, EditGates.DEFAULTS);

        assertEquals(
                List.of(
                        Component.translatable(RiskStrip.SUMMARY_RISK_KEY, 13),
                        Component.translatable(RiskStrip.GENDER_KEY + "male")
                                .append(", ")
                                .append(Component.translatable(GeneGrid.KEY + "unsure", 30))),
                lines);
        assertEquals(1, RiskStrip.summary(risk, new DinoData(), EditGates.DEFAULTS).size());
        for (Component line : lines) {
            assertNamesNoBehaviour(line);
        }
    }

    /**
     * Half chicken DNA counts as a quarter (D868): the strip, its hover text and the Synthesis line
     * show the same halved risk. A unit test has no bound entity tags, so it names the animal.
     */
    @Test
    void chickenShowsTheHalvedRisk() {
        DinoData chicken = halfOf(EntityTypes.CHICKEN);
        Risk halved = riskWithSafeChicken(chicken);
        assertEquals(Component.literal("6%"), RiskStrip.percentText(halved.failureChance()));
        assertEquals(Component.literal("3%"), RiskStrip.percentText(halved.abnormalChance()));
        assertEquals(35, tradeOffArguments(halved)[0], "the trade-off strength of half chicken");
        assertEquals(
                List.of(
                        Component.translatable(
                                RiskStrip.SUMMARY_KEY,
                                6,
                                Component.translatable(RiskStrip.GENDER_KEY + "random"))),
                RiskStrip.summary(halved, chicken, EditGates.DEFAULTS));

        Risk full = riskWithSafeChicken(halfOf(EntityTypes.WOLF));
        assertEquals(Component.literal("25%"), RiskStrip.percentText(full.failureChance()));
        assertEquals(Component.literal("10%"), RiskStrip.percentText(full.abnormalChance()));
        assertEquals(
                Component.translatable(RiskStrip.TRADE_OFF_KEY, 80, 40),
                RiskStrip.tradeOffText(full, RiskCoefficients.DEFAULTS));
    }

    /**
     * The hover text gives the trade-off strength and the smaller cost of an intelligence gain in
     * Composure: with the default weight of 0.5, "20%" and "10%"; with a weight of 1, the same
     * number twice. The weight comes from the coefficients, as the gene values read it.
     */
    @Test
    void theTradeOffTextGivesTheComposureCostOfTheWeight() {
        Risk risk = new Risk(0.13, 0.03, 0.2);
        RiskCoefficients defaults = RiskCoefficients.DEFAULTS;
        RiskCoefficients fullWeight =
                new RiskCoefficients(
                        defaults.failurePerShareSquared(),
                        defaults.failurePerEdit(),
                        defaults.abnormalPerShareSquared(),
                        defaults.abnormalPerEdit(),
                        defaults.tradeOffBase(),
                        defaults.tradeOffPerShareSquared(),
                        defaults.tradeOffPerEdit(),
                        defaults.stressThreshold(),
                        defaults.lonerGroupMax(),
                        defaults.aggressionPercent(),
                        defaults.lowRiskShareFactor(),
                        1.0);

        assertEquals(
                Component.translatable(RiskStrip.TRADE_OFF_KEY, 20, 10),
                RiskStrip.tradeOffText(risk, defaults));
        assertEquals(
                Component.translatable(RiskStrip.TRADE_OFF_KEY, 20, 20),
                RiskStrip.tradeOffText(risk, fullWeight));
    }

    /** The arguments of the hover text of {@code risk} with the default coefficients. */
    private static Object[] tradeOffArguments(Risk risk) {
        Component text = RiskStrip.tradeOffText(risk, RiskCoefficients.DEFAULTS);
        return ((TranslatableContents) text.getContents()).getArgs();
    }

    /** A genome with no edit and a donor at half of the mix. */
    private static DinoData halfOf(EntityType<?> donor) {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.HORSE);
        genome.setBasePercentage(50);
        genome.addEntity(new DinoData.EntityInfo(donor, null), 50);
        return genome;
    }

    private static Risk riskWithSafeChicken(DinoData genome) {
        RiskCoefficients coefficients = RiskCoefficients.DEFAULTS;
        double share =
                GenomeRisk.riskSharePercent(
                        genome,
                        type -> type == EntityTypes.CHICKEN,
                        coefficients.lowRiskShareFactor());
        return GenomeRisk.evaluate(share, genome.editCount(), coefficients);
    }

    @Test
    void aNewChanceShowsItsNumberInTheFrameOfTheChange() {
        RiskStrip strip = new RiskStrip();
        strip.show(new Risk(0, 0, 0.2), RiskCoefficients.DEFAULTS);
        strip.step(1.0 / 60);

        strip.show(new Risk(0.13, 0.03, 0.2), RiskCoefficients.DEFAULTS);

        assertEquals(Component.literal("13%"), strip.hatchText(), "the hatch risk lags");
        assertEquals(Component.literal("3%"), strip.oddText(), "the odd behaviour chance lags");
    }

    /** A text and its arguments name no risk behaviour: only numbers and the gender choice. */
    private static void assertNamesNoBehaviour(Component text) {
        String shown = text.getString().toLowerCase(Locale.ROOT);
        for (RiskBehaviour behaviour : RiskBehaviour.values()) {
            String name = behaviour.getSerializedName().replace('_', ' ');
            assertFalse(
                    behaviour != RiskBehaviour.NONE && shown.contains(name),
                    "the text names " + behaviour + ": " + shown);
        }
        if (text.getContents() instanceof TranslatableContents translatable) {
            for (Object argument : translatable.getArgs()) {
                assertTrue(
                        argument instanceof Number || argument instanceof Component,
                        "an argument is no number: " + argument);
                if (argument instanceof Component part) {
                    assertNamesNoBehaviour(part);
                }
            }
        }
    }
}
