package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.client.sequencer.screen.SynthesisLayout.Tank;
import net.dumbcode.projectnublar.client.sequencer.screen.SynthesisTabRules.Chip;
import net.dumbcode.projectnublar.client.sequencer.screen.SynthesisTabRules.Glow;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.container.CloneDisplaySlot;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.EmptySlotIcon;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.dumbcode.projectnublar.gui.widget.NextInputGlow;
import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.sequencer.rule.SequenceRun;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisRun;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The Synthesis tab (D915). The server supplies the reason and the levels after use. The page keeps
 * only what it needs to show the last press, the changing values and the end of a run. Client
 * thread only.
 */
final class SynthesisPage implements SequencerPage {
    private static final String SEQUENCER = "gui." + Constants.MODID + ".sequencer.";
    static final String KEY = SEQUENCER + "synthesis.";
    private static final Component READY_MESSAGE = Component.translatable(KEY + "message.ready");
    private static final Component UPGRADES = Component.translatable(KEY + "upgrades");
    private static final ExactSpring.Tuning VALUE = new ExactSpring.Tuning(900, 1);
    private static final int SECONDS_PER_MINUTE = 60;

    private final SequencerScreen screen;
    private final SequencerMenu menu;
    private final BeginButton button = new BeginButton(this::press);
    private final EmbryoPicture picture = new EmbryoPicture();
    private final RiskStrip.SummaryLine risk = new RiskStrip.SummaryLine();
    private final StatusChip chip = new StatusChip(SequencerWidgetLooks.CHIP_NEXT);
    private final NextInputGlow glow = new NextInputGlow();
    private final EventMessage message =
            new EventMessage(SequencerSprites.MESSAGE_FRAME, SequencerWidgetLooks.MESSAGE);
    private final SynthesisTabRules.Completions completions = new SynthesisTabRules.Completions();
    private final SynthesisTabRules.Press press = new SynthesisTabRules.Press();
    private final List<SlotPlace> slots = new ArrayList<>(8);
    private final List<TankBar> bars = new ArrayList<>(4);

    private SynthesisLayout layout = new SynthesisLayout(false);
    private int left;
    private int top;
    private int screenLeft;
    private int countdownX;
    private int countdownY;
    private int riskLeft;
    private int stripX;
    private ScreenRectangle embryo = ScreenRectangle.empty();
    private ScreenRectangle arrow = ScreenRectangle.empty();
    private ScreenRectangle begin = ScreenRectangle.empty();
    private ScreenRectangle status = ScreenRectangle.empty();
    private ScreenRectangle upgrades = ScreenRectangle.empty();
    private ScreenRectangle upgradesLabel = ScreenRectangle.empty();
    private FittedText upgradesText = FittedText.EMPTY;
    private int statusTextWidth;
    private FittedText statusText = FittedText.EMPTY;

    private boolean shown;
    private boolean running;
    private boolean hasMessage;
    private double now;
    private @Nullable SynthesisBlock shownReason;
    private int shownPercent = -1;
    private int shownSeconds = -1;
    private float progress;
    private Component countdown = Component.empty();
    private Component timeTip = Component.empty();
    private Component cancelTip = Component.empty();
    private Component spoken = Component.empty();

    SynthesisPage(SequencerScreen screen) {
        this.screen = screen;
        this.menu = screen.getMenu();
    }

    @Override
    public void init(int left, int top, boolean narrow) {
        this.layout = new SynthesisLayout(narrow);
        this.screenLeft = left;
        this.left = SequencerFrameLayout.frameLeft(left, this.screen.width);
        this.top = top;
        this.countdownX = this.left + this.layout.countdownCentreX();
        this.countdownY = top + this.layout.countdownTop();
        this.riskLeft = this.left + this.layout.riskOffset();
        this.stripX = this.left + this.layout.stripX();
        this.embryo = inWindow(this.layout.embryo());
        this.arrow = inWindow(this.layout.arrow());
        this.begin = inWindow(this.layout.begin());
        this.upgrades = inWindow(this.layout.upgrades());
        this.upgradesLabel = inWindow(this.layout.upgradesText());
        Font font = this.screen.getFont();
        this.upgradesText = FittedText.of(UPGRADES, this.upgradesLabel.width(), font, false);
        this.status = inWindow(this.layout.status());
        this.statusTextWidth = this.layout.statusTextWidth();
        this.chip.place(this.status.right(), this.status.top());
        this.message.place(
                MotionSettings.contrast().sprite(SequencerSprites.MESSAGE_FRAME),
                this.left + this.layout.centreX(),
                top + this.layout.messageTop());
        this.button.place(this.begin, font);
        this.screen.addPageWidget(this.button);
        placeSlots();
        placeBars();
        this.shownReason = null;
    }

    private ScreenRectangle inWindow(ScreenRectangle box) {
        return new ScreenRectangle(
                this.left + box.left(), this.top + box.top(), box.width(), box.height());
    }

    private void placeSlots() {
        this.slots.clear();
        boolean narrow = this.layout.narrow();
        place(
                this.menu.waterInputDisplaySlot,
                this.layout.well(Tank.WATER),
                SequencerSprites.SYNTH_SLOT_WATER,
                Glow.WATER,
                narrow);
        place(
                this.menu.sugarInputDisplaySlot,
                this.layout.well(Tank.SUGAR),
                SequencerSprites.SYNTH_SLOT_SUGAR,
                Glow.SUGAR,
                narrow);
        place(
                this.menu.boneMatterInputDisplaySlot,
                this.layout.well(Tank.BONE_MATTER),
                SequencerSprites.SYNTH_SLOT_BONE,
                Glow.BONE_MATTER,
                narrow);
        place(
                this.menu.plantMatterInputDisplaySlot,
                this.layout.well(Tank.PLANT_MATTER),
                SequencerSprites.SYNTH_SLOT_PLANT,
                Glow.PLANT_MATTER,
                narrow);
        place(
                this.menu.embryoInputDisplaySlot,
                this.layout.input(),
                SequencerSprites.SYNTH_SLOT_EMBRYO,
                Glow.EMBRYO,
                false);
        place(
                this.menu.synthesisOutputDisplaySlot,
                this.layout.output(),
                SequencerSprites.SYNTH_SLOT_RESULT,
                Glow.RESULT,
                false);
        place(
                this.menu.chipDisplaySlot,
                this.layout.chipWell(),
                SequencerSprites.SYNTH_SLOT_CHIP,
                Glow.NONE,
                true);
        place(
                this.menu.tankDisplaySlot,
                this.layout.tankWell(),
                SequencerSprites.SYNTH_SLOT_TANK,
                Glow.NONE,
                true);
    }

    private void place(
            CloneDisplaySlot slot,
            ScreenRectangle well,
            Identifier sprite,
            Glow target,
            boolean drawWell) {
        ScreenRectangle box = inWindow(well);
        int x = box.left() + SynthesisLayout.ITEM_INSET;
        int y = box.top() + SynthesisLayout.ITEM_INSET;
        EmptySlotIcon icon = SequencerWidgetLooks.slotIcon(sprite, Component.empty(), 0);
        icon.place(x, y);
        // Vanilla draws and clicks slots from the wide screen's origin, even in a narrow window.
        slot.x = x - this.screenLeft;
        slot.y = y - this.top;
        this.slots.add(new SlotPlace(slot, box, icon, target, drawWell));
    }

    private void placeBars() {
        this.bars.clear();
        this.bars.add(
                new TankBar(
                        Tank.WATER,
                        "water",
                        SequencerSprites.SYNTH_FILL_WATER,
                        SequencerBlockEntity.DATA_WATER_LEVEL,
                        SequencerBlockEntity.DATA_WATER_COST));
        this.bars.add(
                new TankBar(
                        Tank.SUGAR,
                        "sugar",
                        SequencerSprites.SYNTH_FILL_SUGAR,
                        SequencerBlockEntity.DATA_SUGAR_LEVEL,
                        SequencerBlockEntity.DATA_SUGAR_COST));
        this.bars.add(
                new TankBar(
                        Tank.BONE_MATTER,
                        "bone_matter",
                        SequencerSprites.SYNTH_FILL_BONE,
                        SequencerBlockEntity.DATA_BONE_MATTER_LEVEL,
                        SequencerBlockEntity.DATA_BONE_MATTER_COST));
        this.bars.add(
                new TankBar(
                        Tank.PLANT_MATTER,
                        "plant_matter",
                        SequencerSprites.SYNTH_FILL_PLANT,
                        SequencerBlockEntity.DATA_PLANT_MATTER_LEVEL,
                        SequencerBlockEntity.DATA_PLANT_MATTER_COST));
    }

    @Override
    public void onShown() {
        if (!this.shown) {
            this.shown = true;
            this.shownReason = null;
            this.now = this.screen.frameSeconds();
            for (TankBar bar : this.bars) {
                bar.snap();
            }
        }
        for (SlotPlace place : this.slots) {
            place.slot().setActive(true);
        }
        update();
    }

    @Override
    public void onHidden() {
        this.shown = false;
        this.hasMessage = false;
        this.completions.leave();
        this.button.hide();
        for (SlotPlace place : this.slots) {
            place.slot().setActive(false);
        }
    }

    @Override
    public void containerTick() {
        this.press.tick();
        if (this.shown) {
            update();
        }
    }

    private int done() {
        return this.menu.getDataSlot(SequencerBlockEntity.DATA_SYNTHESIS_DONE);
    }

    /** Send the command on the button. A late Begin must never cancel another player's run. */
    private void press() {
        if (!this.shown || this.screen.showInventory() || !this.button.active) {
            return;
        }
        if (this.running) {
            var gameMode = Minecraft.getInstance().gameMode;
            if (gameMode == null) {
                return;
            }
            gameMode.handleInventoryButtonClick(
                    this.menu.containerId, SequencerMenu.MenuButton.CANCEL_SYNTH.getId());
            this.press.cancel();
        } else {
            this.screen.sendBasePick(SpeciesList.selectedIn(this.screen.children()), true);
            this.press.begin(done());
        }
        update();
    }

    /** Read the menu again after a pop-up. Its old copy of the button flags can be stale. */
    private void update() {
        SynthesisBlock reason =
                SynthesisBlock.byId(
                        this.menu.getDataSlot(SequencerBlockEntity.DATA_SYNTHESIS_BLOCK));
        int done = done();
        if (reason != SynthesisBlock.WAIT && noteCompletion(this.completions, this.press, done)) {
            this.hasMessage = true;
            this.message.show(
                    READY_MESSAGE, SequencerSprites.MESSAGE_ACCENT, this.screen.frameSeconds());
        }
        boolean serverOn = ((SequencerBlockEntity) this.menu.machine()).isSynthesizing();
        boolean on = this.press.running(serverOn, reason, done);
        this.button.visible = this.shown;
        this.button.active =
                SynthesisTabRules.canPress(this.shown, this.screen.showInventory(), on, reason);
        int ticks =
                on && serverOn ? this.menu.getDataSlot(SequencerBlockEntity.DATA_SYNTH_TIME) : 0;
        int total = this.menu.getDataSlot(SequencerBlockEntity.DATA_MAX_SYNTH_TIME);
        this.progress = total > 0 ? Math.clamp((float) ticks / total, 0F, 1F) : 0;
        int percent = SynthesisTabRules.progressPercent(ticks, total);
        int seconds = SequenceRun.secondsLeft(ticks, total);
        boolean stateChanged =
                on != this.running || reason != this.shownReason || percent != this.shownPercent;
        if (stateChanged) {
            this.running = on;
            this.shownReason = reason;
            this.shownPercent = percent;
            showState(reason, percent);
        }
        if (on && (stateChanged || seconds != this.shownSeconds)) {
            updateTime(seconds, percent);
        }
    }

    /** Show the end of the run while the block update still has the switch on. */
    static boolean noteCompletion(
            SynthesisTabRules.Completions completions, SynthesisTabRules.Press press, int done) {
        if (!completions.changed(done)) {
            return false;
        }
        press.cancel();
        return true;
    }

    private void updateTime(int seconds, int percent) {
        if (seconds != this.shownSeconds) {
            this.shownSeconds = seconds;
            this.countdown =
                    seconds < SECONDS_PER_MINUTE
                            ? Component.translatable(KEY + "time.seconds", seconds)
                            : Component.translatable(
                                    KEY + "time.minutes",
                                    seconds / SECONDS_PER_MINUTE,
                                    seconds % SECONDS_PER_MINUTE);
        }
        this.timeTip =
                seconds < SECONDS_PER_MINUTE
                        ? Component.translatable(SEQUENCER + "helix.seconds", seconds, percent)
                        : Component.translatable(
                                SEQUENCER + "helix.minutes",
                                seconds / SECONDS_PER_MINUTE,
                                seconds % SECONDS_PER_MINUTE,
                                percent);
        this.cancelTip =
                this.button.text().cut()
                        ? CommonComponents.joinLines(this.button.text().full(), this.timeTip)
                        : this.timeTip;
    }

    private void showState(SynthesisBlock reason, int percent) {
        Chip state = SynthesisTabRules.chip(this.running, reason);
        Component explanation = explanation(reason);
        SynthesisBlock off = SynthesisTabRules.offReason(this.running, reason);
        @Nullable
        Component tip =
                off == SynthesisBlock.NONE || off == SynthesisBlock.WAIT
                        ? null
                        : Component.translatable(KEY + "begin.off", explanation);
        this.button.show(SynthesisTabRules.begin(this.running, reason), tip, this.screen.getFont());
        showGlow(SynthesisTabRules.glow(this.running, reason));
        switch (state) {
            case HIDDEN -> this.statusText = FittedText.EMPTY;
            case FAULT -> showChip(explanation, SequencerWidgetLooks.CHIP_FAULT);
            case NEXT -> showChip(explanation, SequencerWidgetLooks.CHIP_NEXT);
            case READY ->
                    showChip(
                            Component.translatable(KEY + "chip.ready"),
                            SequencerWidgetLooks.CHIP_DONE);
            case RUNNING ->
                    showChip(
                            Component.translatable(KEY + "chip.synthesizing", percent),
                            SequencerWidgetLooks.CHIP_RUN);
            case DONE ->
                    showChip(
                            Component.translatable(SEQUENCER + "chip.done"),
                            SequencerWidgetLooks.CHIP_DONE);
        }
        // Vanilla skips disabled buttons. Speak the reason once, and keep Done with Output full.
        this.spoken = this.statusText.full();
        if (tip != null) {
            this.spoken =
                    state == Chip.DONE ? CommonComponents.joinForNarration(this.spoken, tip) : tip;
        }
    }

    private static Component explanation(SynthesisBlock reason) {
        return switch (reason) {
            case NONE, WAIT -> Component.empty();
            case OUTPUT_FULL -> Component.translatable(MachineIssue.OUTPUT_FULL.translationKey());
            case NO_POWER -> Component.translatable(MachineIssue.NO_POWER.translationKey());
            case DRIVE -> Component.translatable(SEQUENCER + "chip.drive");
            case DINOSAUR -> Component.translatable(DonorRows.NO_DINOSAUR_KEY);
            case DNA ->
                    Component.translatable(
                            AnimalPicker.NEEDS_DNA_KEY,
                            NublarConfig.editing().gates().cloneThreshold());
            case WATER -> Component.translatable(KEY + "chip.water");
            case SUGAR -> Component.translatable(KEY + "chip.sugar");
            case BONE_MATTER -> Component.translatable(KEY + "chip.bone_matter");
            case PLANT_MATTER -> Component.translatable(KEY + "chip.plant_matter");
            case EMBRYO -> Component.translatable(KEY + "chip.embryo");
        };
    }

    private void showChip(Component text, StatusChip.Look look) {
        this.statusText =
                FittedText.of(text, this.statusTextWidth, this.screen.getFont(), look.bold());
        this.chip.show(this.statusText.shown(), look);
    }

    private void showGlow(Glow target) {
        if (target == Glow.NONE) {
            this.glow.hide();
        } else if (target == Glow.BEGIN) {
            glowAt(this.begin, SequencerWidgetLooks.BEGIN_GLOW);
        } else {
            for (int i = 0; i < this.slots.size(); i++) {
                SlotPlace place = this.slots.get(i);
                if (place.target() == target) {
                    glowAt(
                            place.box(),
                            target == Glow.RESULT
                                    ? SequencerWidgetLooks.RESULT_GLOW
                                    : SequencerWidgetLooks.WELL_GLOW);
                    return;
                }
            }
        }
    }

    private void glowAt(ScreenRectangle box, NextInputGlow.Look look) {
        this.glow.show(look, box.left(), box.top(), box.width(), box.height());
    }

    @Override
    public void extract(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        double seconds = this.screen.frameSeconds();
        double step = seconds - this.now;
        this.now = seconds;
        update();
        Font font = this.screen.getFont();
        extractArt(graphics);
        this.picture.extract(
                graphics, this.embryo.left(), this.embryo.top(), this.progress, 1, 0, 0);
        if (this.running) {
            extractProgress(graphics, font);
        }
        for (int i = 0; i < this.bars.size(); i++) {
            this.bars.get(i).extract(graphics, font, step);
        }
        extractSlots(graphics, font);
        if (this.statusText != FittedText.EMPTY) {
            // StatusChip anchors its right edge. Keep the icon at the left as the text changes.
            graphics.pose().pushMatrix();
            graphics.pose().translate(this.statusText.width() - this.statusTextWidth, 0);
            this.chip.extract(graphics, font, this.now, this.running);
            graphics.pose().popMatrix();
        }
        this.button.stepLight(step, mouseX, mouseY, this.screen.isLastInputKeyboard());
        this.button.extract(graphics, font);
        this.glow.extract(graphics, this.now);
        this.risk.extract(graphics, font, this.menu, this.riskLeft, this.top);
        if (this.hasMessage) {
            this.message.extract(graphics, font, this.now);
        }
        this.screen.extractSlotPopup(graphics);
    }

    private void extractArt(GuiGraphicsExtractor graphics) {
        int height = SynthesisLayout.TEXTURE_HEIGHT;
        int colour = this.screen.pageArtColour();
        if (!this.layout.narrow()) {
            int right = SynthesisLayout.RIGHT_U;
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.SYNTH_PAGE,
                    this.left,
                    this.top,
                    0,
                    0,
                    SynthesisLayout.STRIP_U,
                    height,
                    SynthesisLayout.TEXTURE_WIDTH,
                    height,
                    colour);
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.SYNTH_PAGE,
                    this.left + right,
                    this.top,
                    right,
                    0,
                    SequencerFrameLayout.WIDE_WIDTH - right,
                    height,
                    SynthesisLayout.TEXTURE_WIDTH,
                    height,
                    colour);
        }
        int v = SynthesisLayout.STRIP_BOTTOM_V;
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.SYNTH_PAGE,
                this.stripX,
                this.top + v,
                SynthesisLayout.STRIP_U,
                v,
                SynthesisLayout.EMBRYO_SIZE,
                height - v,
                SynthesisLayout.TEXTURE_WIDTH,
                height,
                colour);
    }

    private void extractProgress(GuiGraphicsExtractor graphics, Font font) {
        int lit = (int) (this.arrow.width() * this.progress);
        if (lit > 0) {
            graphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.SYNTH_PAGE,
                    this.arrow.left(),
                    this.arrow.top(),
                    SynthesisLayout.ARROW_U,
                    SynthesisLayout.ARROW_V,
                    lit,
                    this.arrow.height(),
                    SynthesisLayout.TEXTURE_WIDTH,
                    SynthesisLayout.TEXTURE_HEIGHT);
        }
        graphics.centeredText(
                font,
                this.countdown,
                this.countdownX,
                this.countdownY,
                MotionSettings.contrast().dimText());
    }

    private void extractSlots(GuiGraphicsExtractor graphics, Font font) {
        sprite(graphics, SequencerSprites.SYNTH_UPGRADES_BOX, this.upgrades);
        graphics.text(
                font,
                this.upgradesText.shown(),
                this.upgradesLabel.left(),
                this.upgradesLabel.top(),
                SequencerWidgetLooks.SYNTH_TEXT,
                true);
        for (int i = 0; i < this.slots.size(); i++) {
            SlotPlace place = this.slots.get(i);
            if (place.drawWell()) {
                ScreenRectangle box = place.box();
                graphics.blit(
                        RenderPipelines.GUI_TEXTURED,
                        SequencerSprites.SYNTH_PAGE,
                        box.left(),
                        box.top(),
                        SynthesisLayout.WELL_U,
                        SynthesisLayout.WELL_V,
                        box.width(),
                        box.height(),
                        SynthesisLayout.TEXTURE_WIDTH,
                        SynthesisLayout.TEXTURE_HEIGHT);
            }
            if (!place.slot().hasItem()) {
                place.icon().extract(graphics, font, false);
            }
        }
    }

    private static void sprite(GuiGraphicsExtractor graphics, Identifier id, ScreenRectangle box) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED, id, box.left(), box.top(), box.width(), box.height());
    }

    @Override
    public @Nullable Component tooltip(int mouseX, int mouseY) {
        if (this.begin.containsPoint(mouseX, mouseY)) {
            return this.running ? this.cancelTip : this.button.tip();
        }
        if (this.running && this.arrow.containsPoint(mouseX, mouseY)) {
            return this.timeTip;
        }
        if (this.statusText.cut()
                && this.status.containsPoint(mouseX, mouseY)
                && mouseX < this.status.right() - this.statusTextWidth + this.statusText.width()) {
            return this.statusText.full();
        }
        if (this.upgradesText.cut() && this.upgradesLabel.containsPoint(mouseX, mouseY)) {
            return this.upgradesText.full();
        }
        for (int i = 0; i < this.bars.size(); i++) {
            TankBar bar = this.bars.get(i);
            if (bar.overCutName(mouseX, mouseY)) {
                return bar.name;
            }
        }
        return null;
    }

    @Override
    public Component narration() {
        return this.hasMessage && this.message.isShowing(this.now)
                ? CommonComponents.joinForNarration(this.spoken, READY_MESSAGE)
                : this.spoken;
    }

    private record SlotPlace(
            CloneDisplaySlot slot,
            ScreenRectangle box,
            EmptySlotIcon icon,
            Glow target,
            boolean drawWell) {}

    /** Each corner uses the same bar. The amount changes at once while the fill moves. */
    private final class TankBar {
        private final Tank tank;
        private final Component name;
        private final Identifier gradient;
        private final int levelIndex;
        private final int costIndex;
        private final int limitIndex;
        private final ScreenRectangle track;
        private final ScreenRectangle fill;
        private final int nameY;
        private final int amountRight;
        private final int belowY;
        private final ExactSpring spring = new ExactSpring(VALUE, 0);

        private FittedText fittedName = FittedText.EMPTY;
        private Component amount = Component.empty();
        private int amountX;
        private int amountY;
        private int shownLimit = -1;
        private int shownAmount = -1;

        TankBar(Tank tank, String key, Identifier gradient, int levelIndex, int costIndex) {
            this.tank = tank;
            this.name = Component.translatable(KEY + "tank." + key);
            this.gradient = gradient;
            this.levelIndex = levelIndex;
            this.costIndex = costIndex;
            this.limitIndex =
                    tank == Tank.WATER
                            ? SequencerBlockEntity.DATA_MAX_WATER_LEVEL
                            : SequencerBlockEntity.DATA_MAX_PLANT_MATTER_LEVEL;
            this.track = inWindow(layout.track(tank));
            this.fill = inWindow(layout.fill(tank));
            this.nameY = top + layout.nameTop(tank);
            this.amountRight = left + layout.amountRight(tank);
            this.belowY = top + layout.amountTop(tank, true);
            snap();
        }

        void snap() {
            this.spring.snap(menu.getDataSlot(this.levelIndex));
        }

        private Component amountText(int value, int limit) {
            return (this.tank == Tank.WATER
                            ? Component.translatable(KEY + "amount.percent", value)
                            : Component.translatable(KEY + "amount.count", value, limit))
                    .withStyle(ChatFormatting.BOLD);
        }

        /** Reserve the widest amount so that the name stays in place as a tank empties. */
        private void updateText(Font font, int level, int limit) {
            int value =
                    this.tank == Tank.WATER ? SynthesisTabRules.waterPercent(level, limit) : level;
            if (limit == this.shownLimit && value == this.shownAmount) {
                return;
            }
            this.amount = amountText(value, limit);
            this.amountX = this.amountRight - font.width(this.amount);
            if (limit != this.shownLimit) {
                int full = this.tank == Tank.WATER ? 100 : limit;
                int widest = font.width(amountText(full, limit));
                boolean below = layout.amountBelow(this.tank, font.width(this.name), widest);
                this.amountY = below ? this.belowY : this.nameY;
                int room = below ? this.fill.width() : Math.max(0, this.fill.width() - widest);
                this.fittedName = FittedText.of(this.name, room, font, false);
            }
            this.shownLimit = limit;
            this.shownAmount = value;
        }

        boolean overCutName(int x, int y) {
            return this.fittedName.cut()
                    && x >= this.fill.left()
                    && x < this.fill.left() + this.fittedName.width()
                    && y >= this.nameY
                    && y < this.nameY + SynthesisLayout.TEXT_HEIGHT;
        }

        void extract(GuiGraphicsExtractor graphics, Font font, double step) {
            int level = menu.getDataSlot(this.levelIndex);
            int limit = menu.getDataSlot(this.limitIndex);
            int use = menu.getDataSlot(this.costIndex);
            boolean low = SynthesisRun.isLow(level, use);
            int colour = low ? SequencerWidgetLooks.NEXT_COLOUR : SequencerWidgetLooks.SYNTH_TEXT;
            sprite(graphics, SequencerSprites.SYNTH_TANK_TRACK, this.track);
            if (limit <= 0) {
                return;
            }
            if (MotionSettings.reducedMotion()) {
                this.spring.snap(level);
            } else {
                this.spring.set(level);
                this.spring.step(step);
            }
            int lit = SynthesisTabRules.lit(this.fill.width(), this.spring.value(), limit);
            band(graphics, lit, 0, 2, 4);
            band(graphics, lit, 1, 1, 6);
            band(graphics, lit, 2, 0, 8);
            int tick = SynthesisTabRules.tickX(this.fill.width(), use, limit);
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.SYNTH_TICK,
                    this.fill.left() + tick,
                    this.fill.top() - SynthesisLayout.TICK_RISE,
                    1,
                    SynthesisLayout.TICK_HEIGHT,
                    colour);
            updateText(font, level, limit);
            graphics.text(
                    font, this.fittedName.shown(), this.fill.left(), this.nameY, colour, true);
            graphics.text(
                    font,
                    this.amount,
                    this.amountX,
                    this.amountY,
                    low ? colour : MotionSettings.contrast().dimText(),
                    true);
        }

        /** All three bands sample the same gradient. Very short fills omit the narrower bands. */
        private void band(GuiGraphicsExtractor graphics, int lit, int cut, int v, int height) {
            int width = lit - 2 * cut;
            if (width > 0) {
                graphics.blitSprite(
                        RenderPipelines.GUI_TEXTURED,
                        this.gradient,
                        lit,
                        this.fill.height(),
                        cut,
                        v,
                        this.fill.left() + cut,
                        this.fill.top() + v,
                        width,
                        height);
            }
        }
    }
}
