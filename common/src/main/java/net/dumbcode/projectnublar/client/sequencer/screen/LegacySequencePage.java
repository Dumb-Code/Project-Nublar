package net.dumbcode.projectnublar.client.sequencer.screen;

import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.ProjectNublar;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.api.util.NublarMath;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.client.widget.IsolatedDataDisplayWidget;
import net.dumbcode.projectnublar.client.widget.LegacySequencerHelpers;
import net.dumbcode.projectnublar.client.widget.SequenceDataDisplayWidget;
import net.dumbcode.projectnublar.client.widget.TextScrollBox;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.EmptySlotIcon;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.dumbcode.projectnublar.gui.widget.NextInputGlow;
import net.dumbcode.projectnublar.gui.widget.ProgressWidget;
import net.dumbcode.projectnublar.gui.widget.ScrollingButtonListWidget;
import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * The Sequence tab of the screen before the framework: the sample list, the Regular and Isolated
 * views, the details box, the turning animal and the helix bar, cut out of the old screen with no
 * change of look or rule. Task 17 replaces it. It ignores the narrow window (decision 15).
 *
 * <p>Over it, the parts that let a player use the machine with no guide (Task 16), at the places of
 * the approved mock-up: one pulsing glow on the input needed next, a faint icon in each empty slot
 * with a label under the one needed next, the status chip at the top right, and an event message
 * such as "+4% Velociraptor DNA" when a run puts DNA on the drive ({@link SequenceTabRules}).
 */
final class LegacySequencePage implements SequencerPage {
    private static final Identifier PAGE = Constants.modLoc("textures/gui/sequencer_page.png");
    private static final Identifier SPIRAL = Constants.modLoc("textures/gui/dna_spiral.png");
    private static final int WIDTH = SequencerFrameLayout.WIDE_WIDTH;
    private static final int HEIGHT = SequencerFrameLayout.HEIGHT;
    private static final String KEY = "gui." + Constants.MODID + ".sequencer.";

    /** The mock-up's 21 px slot boxes, where a glow goes: drive, input and leftover. */
    private static final int SLOT_BOX = 21;

    private static final int DRIVE_BOX_X = 8;
    private static final int DRIVE_BOX_Y = 42;
    private static final int SAMPLE_BOX_X = 24;
    private static final int LEFTOVER_BOX_X = 305;
    private static final int LOWER_BOX_Y = 150;

    /** The places of the slots' items: the display slots of the menu. */
    private static final int DRIVE_ITEM_X = 11;

    private static final int DRIVE_ITEM_Y = 45;
    private static final int SAMPLE_ITEM_X = 27;
    private static final int LEFTOVER_ITEM_X = 308;
    private static final int LOWER_ITEM_Y = 153;

    /** The chip's right edge and top, and the message's middle and top (the mock-up). */
    private static final int CHIP_RIGHT = 340;

    private static final int CHIP_TOP = 21;
    private static final int MESSAGE_CENTRE_X = 176;
    private static final int MESSAGE_TOP = 178;
    private static final int PERCENT = 100;

    private final SequencerScreen screen;
    private final SequencerMenu menu;
    private final LegacyEntityPreview previews;
    private int left;
    private int top;
    private boolean shown;
    private ProgressWidget progressWidget;
    private ScrollingButtonListWidget<SequencerScreen> listWidget;
    private ScrollingButtonListWidget<SequencerScreen> isolatedWidget;
    private TextScrollBox textScrollBox;
    private TextScrollBox isolatedTextScrollBox;
    private @Nullable LivingEntity selectedDino;

    private final NextInputGlow glow = new NextInputGlow();
    private final EmptySlotIcon driveIcon =
            SequencerWidgetLooks.slotIcon(
                    SequencerSprites.SLOT_DRIVE, Component.translatable(KEY + "slot.drive"));
    private final EmptySlotIcon sampleIcon =
            SequencerWidgetLooks.slotIcon(
                    SequencerSprites.SLOT_SAMPLE, Component.translatable(KEY + "slot.sample"));
    private final EmptySlotIcon leftoverIcon =
            SequencerWidgetLooks.slotIcon(
                    SequencerSprites.SLOT_LEFTOVER, Component.translatable(KEY + "slot.leftover"));
    private final StatusChip chip = new StatusChip(SequencerWidgetLooks.CHIP_NEXT);
    private final EventMessage message =
            new EventMessage(SequencerSprites.MESSAGE_FRAME, SequencerWidgetLooks.MESSAGE);
    private int nextInput = SequenceTabRules.NONE;
    private SequenceTabRules.@Nullable Chip shownChip;
    private int shownPercent = -1;
    private int shownIssues = -1;

    /** The drive data at the last tick, and whether the drive slot held a drive then. */
    private DriveData lastDrive = DriveData.EMPTY;

    private boolean hadDrive;

    /**
     * Makes the page of a screen.
     *
     * @param screen the frame that hosts the page
     * @param previews the turning animals of the screen
     */
    LegacySequencePage(SequencerScreen screen, LegacyEntityPreview previews) {
        this.screen = screen;
        this.menu = screen.getMenu();
        this.previews = previews;
    }

    @Override
    public void init(int left, int top, boolean narrow) {
        this.left = left;
        this.top = top;
        driveIcon.place(left + DRIVE_ITEM_X, top + DRIVE_ITEM_Y);
        sampleIcon.place(left + SAMPLE_ITEM_X, top + LOWER_ITEM_Y);
        leftoverIcon.place(left + LEFTOVER_ITEM_X, top + LOWER_ITEM_Y);
        chip.place(left + CHIP_RIGHT, top + CHIP_TOP);
        message.place(
                MotionSettings.contrast().sprite(SequencerSprites.MESSAGE_FRAME),
                left + MESSAGE_CENTRE_X,
                top + MESSAGE_TOP);
        progressWidget =
                new ProgressWidget(
                        left + 56,
                        top + 152,
                        241,
                        19,
                        null,
                        SPIRAL,
                        -1,
                        () -> {
                            if (menu.getDataSlot(1) == 0) {
                                return 0F;
                            }
                            return (menu.getDataSlot(0)) / (float) menu.getDataSlot(1);
                        },
                        true,
                        false) {
                    @Override
                    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
                        return false;
                    }

                    /**
                     * Takes the pointer only on the Sequence tab, the one tab that draws the bar,
                     * so a widget under it on another tab gets the click. 26.2 {@code
                     * ContainerEventHandler.mouseClicked} ends a click at the first child under the
                     * pointer, and this bar is the first child: on the Edit tab it would end every
                     * click on the right part of the lowest DNA sliders whenever 6 or more show.
                     * The tooltip does not use this test; it follows {@code isHovered}, which the
                     * Sequence tab's draw sets.
                     */
                    @Override
                    public boolean isMouseOver(double mouseX, double mouseY) {
                        return shown && super.isMouseOver(mouseX, mouseY);
                    }
                };
        screen.addPageWidget(progressWidget);
        listWidget = panelList(left, top);
        isolatedWidget = panelList(left, top);
        screen.addPageWidget(listWidget);
        screen.addPageWidget(isolatedWidget);
        isolatedWidget.visible = false;
        textScrollBox = new TextScrollBox(left + 210, top + 70, 120, 70, List.of());
        textScrollBox.setBordered(true);
        textScrollBox.setBackgroundColor(0xCF193B59);
        isolatedTextScrollBox =
                new TextScrollBox(left + 36 + 150 + 9, top + 42, 150, 98, List.of());
        isolatedTextScrollBox.setBordered(true);
        isolatedTextScrollBox.setBackgroundColor(0xCF193B59);
        isolatedTextScrollBox.visible = false;
        screen.addPageWidget(textScrollBox);
        screen.addPageWidget(isolatedTextScrollBox);
        buildGeneIsolationMap();
    }

    /** Makes one of the two lists of the page, in the old dark panel with its thin frame. */
    private ScrollingButtonListWidget<SequencerScreen> panelList(int left, int top) {
        return new ScrollingButtonListWidget<>(
                screen, left + 36, top + 42, 150, 102, Component.empty()) {
            @Override
            protected void renderBackground(
                    GuiGraphicsExtractor pGuiGraphics,
                    int pMouseX,
                    int pMouseY,
                    float pPartialTick) {
                LegacySequencerHelpers.drawBorder(
                        pGuiGraphics,
                        getX(),
                        getY(),
                        this.width,
                        this.height,
                        Constants.BORDER_COLOR,
                        1);
                pGuiGraphics.fill(
                        getX() + 1,
                        getY() + 1,
                        getX() + this.width - 1,
                        getY() + this.height - 1,
                        0xCF0F2234);
            }
        };
    }

    /** Switches between the Regular and the Isolated view on a click on their labels. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (mouseX > left + 113 && mouseX < left + 176 && mouseY > top + 21 && mouseY < top + 33) {
            isolatedWidget.visible = false;
            listWidget.visible = true;
            textScrollBox.visible = true;
            isolatedTextScrollBox.visible = false;
            selectedDino = null;
            listWidget.getButtons().forEach(b -> ((SequenceDataDisplayWidget) b).selected = false);
            textScrollBox.setText(List.of());
        }
        if (mouseX > left + 177 && mouseX < left + 240 && mouseY > top + 21 && mouseY < top + 33) {
            isolatedWidget.visible = true;
            listWidget.visible = false;
            textScrollBox.visible = false;
            isolatedTextScrollBox.visible = true;
            selectedDino = null;
            isolatedWidget
                    .getButtons()
                    .forEach(b -> ((IsolatedDataDisplayWidget) b).selected = false);
            isolatedTextScrollBox.setText(List.of());
            buildGeneIsolationMap();
        }
        return false;
    }

    @Override
    public void onShown() {
        shown = true;
        isolatedWidget.visible = false;
        listWidget.visible = true;
        listWidget.active = true;
        textScrollBox.visible = true;
        textScrollBox.active = true;
        isolatedTextScrollBox.visible = false;
        isolatedWidget
                .getButtons()
                .forEach(b -> {
                    ((IsolatedDataDisplayWidget) b).selected = false;
                    b.active = true;
                });
        isolatedTextScrollBox.setText(List.of());
        listWidget
                .getButtons()
                .forEach(b -> {
                    ((SequenceDataDisplayWidget) b).selected = false;
                    b.active = true;
                });

        textScrollBox.setText(List.of());
        menu.dnaInputDisplaySlot.setActive(true);
        menu.emptyVialOutputDisplaySlot.setActive(true);
        menu.storageDisplaySlot.setActive(true);
    }

    @Override
    public void onHidden() {
        shown = false;
        isolatedWidget.visible = false;
        listWidget.visible = false;
        textScrollBox.visible = false;
        isolatedTextScrollBox.visible = false;
        menu.dnaInputDisplaySlot.setActive(false);
        isolatedWidget.getButtons().forEach(b -> ((IsolatedDataDisplayWidget) b).selected = false);
        isolatedTextScrollBox.setText(List.of());
        listWidget.getButtons().forEach(b -> ((SequenceDataDisplayWidget) b).selected = false);
        textScrollBox.setText(List.of());
        menu.slots.forEach(slot -> menu.setActive(slot, false));
        selectedDino = null;
    }

    @Override
    public void extract(
            GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
        int x = left;
        int y = top;
        Font font = screen.getFont();
        guiGraphics.blit(
                RenderPipelines.GUI_TEXTURED,
                PAGE,
                x,
                y,
                0,
                0,
                WIDTH,
                HEIGHT,
                472,
                199,
                screen.pageArtColour());
        progressWidget.setTooltip(
                Tooltip.create(
                        (Component.literal(
                                StringUtil.formatTickDuration(
                                        Mth.floor(
                                                menu.getDataSlot(1)
                                                        - (progressWidget.progress.get()
                                                                * menu.getDataSlot(1))),
                                        SharedConstants.TICKS_PER_SECOND)))));
        progressWidget.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        boolean inventory = screen.showInventory();
        if (inventory) {
            guiGraphics.enableScissor(left, top, left + 87, top + screen.height);
        }
        listWidget.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        isolatedWidget.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        if (inventory) {
            guiGraphics.disableScissor();
            guiGraphics.enableScissor(left + 261, top, left + screen.width, top + screen.height);
        }
        textScrollBox.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        isolatedTextScrollBox.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        if (inventory) {
            guiGraphics.disableScissor();
        }
        extractGuidance(guiGraphics, font);
        // The turning dinosaur comes after the text boxes it overlaps.
        Component text = Component.translatable("button." + Constants.MODID + ".regular");
        int textWidth = font.width(text);
        guiGraphics.text(
                font,
                Component.translatable("button." + Constants.MODID + ".regular"),
                left + 174 - textWidth,
                top + 22,
                0xFFFFFFFF);
        guiGraphics.text(
                font,
                Component.translatable("button." + Constants.MODID + ".isolated"),
                left + 180,
                top + 22,
                0xFFFFFFFF);
        if (selectedDino != null) {
            if (inventory) {
                guiGraphics.enableScissor(
                        left + 261, top, left + screen.width, top + screen.height);
            }
            previews.extractEntity(
                    guiGraphics,
                    left + 270,
                    top + 68,
                    10,
                    new Quaternionf()
                            .rotateZ((float) Math.PI)
                            .rotateY(
                                    Minecraft.getInstance().level.getGameTime()
                                            * 5f
                                            * (float) (Math.PI / 180f)),
                    selectedDino);
            if (inventory) {
                guiGraphics.disableScissor();
            }
        }
        // Last, so the dim covers the whole page.
        screen.extractSlotPopup(guiGraphics);
    }

    /**
     * Draws the glow on the input needed next, the faint icons of the empty slots, the status chip
     * and the event message, over the lists and under the pop-up.
     */
    private void extractGuidance(GuiGraphicsExtractor graphics, Font font) {
        updateGuidance();
        double now = screen.frameSeconds();
        glow.extract(graphics, now);
        if (menu.storageSlot.getItem().isEmpty()) {
            driveIcon.extract(graphics, font, nextInput == SequencerMachine.SLOT_STORAGE);
        }
        if (menu.dnaInputSlot.getItem().isEmpty()) {
            sampleIcon.extract(graphics, font, nextInput == SequencerMachine.SLOT_DNA_INPUT);
        }
        if (menu.emptyVialOutputSlot.getItem().isEmpty()) {
            leftoverIcon.extract(
                    graphics, font, nextInput == SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT);
        }
        boolean runs = (menu.data(MachineMenu.DATA_FLAGS) & MachineBlockEntity.FLAG_ACTIVE) != 0;
        chip.extract(graphics, font, now, runs);
        message.extract(graphics, font, now);
    }

    /**
     * Works out the input needed next and moves the glow to it, then gives the chip a new text when
     * its state, its percent or the issues changed. No allocation while nothing changes.
     */
    private void updateGuidance() {
        int issues = menu.data(MachineMenu.DATA_ISSUES);
        boolean waitsForRoom = (issues & (1 << MachineIssue.OUTPUT_FULL.bit())) != 0;
        nextInput =
                SequenceTabRules.nextInput(
                        !menu.storageSlot.getItem().isEmpty(),
                        SequencerMachine.isSample(menu.dnaInputSlot.getItem()),
                        waitsForRoom);
        if (nextInput == SequencerMachine.SLOT_STORAGE) {
            glow.show(
                    SequencerWidgetLooks.SLOT_GLOW,
                    left + DRIVE_BOX_X,
                    top + DRIVE_BOX_Y,
                    SLOT_BOX,
                    SLOT_BOX);
        } else if (nextInput == SequencerMachine.SLOT_DNA_INPUT) {
            glow.show(
                    SequencerWidgetLooks.SLOT_GLOW,
                    left + SAMPLE_BOX_X,
                    top + LOWER_BOX_Y,
                    SLOT_BOX,
                    SLOT_BOX);
        } else if (nextInput == SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT) {
            glow.show(
                    SequencerWidgetLooks.SLOT_GLOW,
                    left + LEFTOVER_BOX_X,
                    top + LOWER_BOX_Y,
                    SLOT_BOX,
                    SLOT_BOX);
        } else {
            glow.hide();
        }

        SequenceTabRules.Chip state =
                SequenceTabRules.chip(
                        nextInput, !menu.emptyVialOutputSlot.getItem().isEmpty(), issues != 0);
        int percent = state == SequenceTabRules.Chip.SEQUENCING ? progressPercent() : 0;
        if (state == shownChip && percent == shownPercent && issues == shownIssues) {
            return;
        }
        shownChip = state;
        shownPercent = percent;
        shownIssues = issues;
        switch (state) {
            case INSERT_DRIVE ->
                    chip.show(
                            Component.translatable(KEY + "chip.drive"),
                            SequencerWidgetLooks.CHIP_NEXT);
            case INSERT_SAMPLE ->
                    chip.show(
                            Component.translatable(KEY + "chip.sample"),
                            SequencerWidgetLooks.CHIP_NEXT);
            case COLLECT_LEFTOVER ->
                    chip.show(
                            Component.translatable(KEY + "chip.leftover"),
                            SequencerWidgetLooks.CHIP_NEXT);
            case SEQUENCING ->
                    chip.show(
                            Component.translatable(KEY + "chip.sequencing", percent),
                            SequencerWidgetLooks.CHIP_RUN);
            case DONE ->
                    chip.show(
                            Component.translatable(KEY + "chip.done"),
                            SequencerWidgetLooks.CHIP_DONE);
            case FAULT -> chip.show(faultText(issues), SequencerWidgetLooks.CHIP_NEXT);
        }
    }

    private static Component faultText(int issues) {
        MachineIssue top = MachineIssue.top(issues);
        return top == null ? Component.empty() : Component.translatable(top.translationKey());
    }

    /** Returns the run's progress in whole percent, rounded down. */
    private int progressPercent() {
        int total = menu.getDataSlot(SequencerBlockEntity.DATA_TOTAL_SEQUENCING_TIME);
        if (total <= 0) {
            return 0;
        }
        int done = menu.getDataSlot(SequencerBlockEntity.DATA_SEQUENCING_TIME);
        return Math.clamp((long) done * PERCENT / total, 0, PERCENT);
    }

    /** Returns the status chip's text, and the event message while one shows. */
    @Override
    public Component narration() {
        Component event = message.text();
        return event != null && message.isShowing(screen.frameSeconds())
                ? CommonComponents.joinForNarration(chip.text(), event)
                : chip.text();
    }

    /**
     * Shows an event message when a run put DNA on the drive since the last tick: the drive slot
     * held a drive at both ticks and one entry grew (decision 14).
     */
    private void updateMessage() {
        ItemStack stack = menu.storageSlot.getItem();
        boolean hasDrive = !stack.isEmpty();
        // read only: component values are shared between stack copies
        DriveData drive = DriveData.fromStack(stack);
        if (hasDrive && hadDrive && drive != lastDrive) {
            SequenceTabRules.DriveGain gain = SequenceTabRules.gain(lastDrive, drive);
            if (gain != null) {
                message.show(
                        Component.translatable(
                                KEY + "message.dna",
                                SequenceTabRules.percentText(gain.gainedHundredths()),
                                gain.species().getDescription()),
                        SequencerSprites.MESSAGE_ACCENT,
                        screen.frameSeconds());
            }
        }
        lastDrive = drive;
        hadDrive = hasDrive;
    }

    /**
     * Shows an event message when the drive gained DNA, and fills the sample list again when the
     * drive's entry count changes.
     */
    @Override
    public void containerTick() {
        updateMessage();
        if (menu.storageSlot.getItem().has(DataComponentInit.DISK_STORAGE.get())) {
            // read only: component values are shared between stack copies
            DriveData storage = DriveData.fromStack(menu.storageSlot.getItem());
            if (storage.ids().size() != listWidget.size()) {
                listWidget.clearButtons();
                storage.ids()
                        .forEach(key -> {
                            listWidget.addButton(
                                    new SequenceDataDisplayWidget(
                                            0,
                                            0,
                                            120,
                                            14,
                                            () -> menu.storageSlot.getItem(),
                                            key,
                                            (button, selected) -> {
                                                if (selected) {
                                                    // read only: component values are shared
                                                    // between stack copies
                                                    DriveData drive =
                                                            DriveData.fromStack(
                                                                    menu.storageSlot.getItem());
                                                    DNAData data =
                                                            LegacySequencerHelpers.legacySample(
                                                                    drive, button.getValue());
                                                    textScrollBox.setText(
                                                            List.of(
                                                                    data.getFormattedType()
                                                                            .withStyle(
                                                                                    ChatFormatting
                                                                                            .GOLD),
                                                                    Component.literal("Time Period")
                                                                            .withStyle(
                                                                                    ChatFormatting
                                                                                            .UNDERLINE),
                                                                    Component.literal("Cretaceous")
                                                                            .withStyle(
                                                                                    ChatFormatting
                                                                                            .AQUA),
                                                                    Component.literal("Diet")
                                                                            .withStyle(
                                                                                    ChatFormatting
                                                                                            .UNDERLINE),
                                                                    Component.literal("Apple")));
                                                    selectedDino =
                                                            (LivingEntity)
                                                                    previews.createPreview(
                                                                            data.getEntityType());
                                                    listWidget
                                                            .getButtons()
                                                            .forEach(b -> {
                                                                if (b != button) {
                                                                    ((SequenceDataDisplayWidget) b)
                                                                                    .selected =
                                                                            false;
                                                                }
                                                            });
                                                } else {
                                                    textScrollBox.setText(List.of());
                                                    selectedDino = null;
                                                }
                                            }),
                                    true,
                                    0);
                        });
            }
        } else if (listWidget.size() > 0) {
            listWidget.clearButtons();
        }
    }

    /** Fills the Isolated list: each gene that a sample on the drive gives, with its share. */
    private void buildGeneIsolationMap() {
        isolatedWidget.clearButtons();
        if (!menu.storageSlot.getItem().has(DataComponentInit.DISK_STORAGE.get())) {
            return;
        }
        // read only: component values are shared between stack copies
        DriveData storage = DriveData.fromStack(menu.storageSlot.getItem());
        GeneInit.GENES
                .getRegistrar()
                .forEach(gene -> {
                    double totalPercent = 0;
                    String geneInfo = ProjectNublar.checkReplace(gene.name()) + " ";
                    for (String key : storage.ids()) {
                        DNAData data = LegacySequencerHelpers.legacySample(storage, key);
                        if (Genes.GENE_STORAGE.get(gene).stream()
                                .map(Pair::getFirst)
                                .toList()
                                .contains(data.getEntityType())) {
                            totalPercent += data.getDnaPercentage();
                        }
                    }
                    double genePercent = totalPercent / Genes.GENE_STORAGE.get(gene).size();
                    if (totalPercent > 0) {
                        isolatedWidget.addButton(
                                new IsolatedDataDisplayWidget(
                                        0,
                                        0,
                                        120,
                                        14,
                                        geneInfo + NublarMath.round(genePercent * 100, 2) + "%",
                                        (button, selected) -> {
                                            if (selected) {
                                                List<Component> dinoDnas = new ArrayList<>();
                                                List<EntityType<?>> entities =
                                                        new ArrayList<>(
                                                                Genes.GENE_STORAGE
                                                                        .get(gene)
                                                                        .stream()
                                                                        .map(Pair::getFirst)
                                                                        .toList());
                                                // read only: component values are shared between
                                                // stack copies
                                                DriveData current =
                                                        DriveData.fromStack(
                                                                menu.storageSlot.getItem());
                                                for (String key : current.ids()) {
                                                    DNAData data =
                                                            LegacySequencerHelpers.legacySample(
                                                                    current, key);
                                                    if (Genes.GENE_STORAGE.get(gene).stream()
                                                            .map(Pair::getFirst)
                                                            .toList()
                                                            .contains(data.getEntityType())) {
                                                        entities.remove(data.getEntityType());
                                                        dinoDnas.add(
                                                                data.getFormattedType()
                                                                        .append(" ")
                                                                        .append(
                                                                                data
                                                                                        .getFormattedDNANoDescriptor()));
                                                    }
                                                }
                                                for (EntityType<?> entity : entities) {
                                                    dinoDnas.add(
                                                            entity.getDescription()
                                                                    .copy()
                                                                    .append(" ")
                                                                    .append("0%"));
                                                }
                                                isolatedTextScrollBox.setText(dinoDnas);
                                                isolatedWidget
                                                        .getButtons()
                                                        .forEach(b -> {
                                                            if (b != button) {
                                                                ((IsolatedDataDisplayWidget) b)
                                                                                .selected =
                                                                        false;
                                                            }
                                                        });
                                            } else {
                                                isolatedTextScrollBox.setText(List.of());
                                            }
                                        }),
                                true,
                                0);
                    }
                });
    }
}
