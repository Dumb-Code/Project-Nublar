package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.api.util.NublarMath;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.client.widget.DNASlider;
import net.dumbcode.projectnublar.client.widget.EntityWidget;
import net.dumbcode.projectnublar.client.widget.GeneButton;
import net.dumbcode.projectnublar.client.widget.GeneEditHost;
import net.dumbcode.projectnublar.client.widget.GeneHolder;
import net.dumbcode.projectnublar.client.widget.GeneSlider;
import net.dumbcode.projectnublar.client.widget.LegacySequencerHelpers;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gui.widget.NGLSlider;
import net.dumbcode.projectnublar.gui.widget.ScrollingButtonListWidget;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * The Edit tab of the screen before the framework: the Basic view with the DNA sliders and the
 * animal list, the Advanced view with the gene buttons and the gene control, and the preview of the
 * animal beside the player, cut out of the old screen with no change of look or rule. F1.5 rebuilds
 * it. It ignores the narrow window (decision 15).
 */
final class LegacyEditPage implements SequencerPage, GeneEditHost {
    private static final Identifier EDIT = Constants.modLoc("textures/gui/edit_page.png");

    /** Number of secondary (non-base) DNA sliders; their construction is identical. */
    private static final int SUB_SLIDER_COUNT = 8;

    private static final int HEIGHT = SequencerFrameLayout.HEIGHT;

    private final SequencerScreen screen;
    private final SequencerMenu menu;
    private final LegacyEntityPreview previews;
    private final List<DNASlider> dNASliders = new ArrayList<>();
    private final List<GeneButton> geneButtons = new ArrayList<>();
    private final List<NGLSlider> alreadyChanged = new ArrayList<>();
    private final DinoData dinoData;
    private int left;
    private int top;
    private int activeSliders = 0;
    private ScrollingButtonListWidget<SequencerScreen> entityList;
    private boolean isAdvanced;
    private Genes.@Nullable Gene selectedGene = null;

    /** The gene data that unlocked the gene buttons; null while the Advanced view does not show. */
    private @Nullable GeneTable unlockedBy;

    private GeneHolder slider;
    private @Nullable LivingEntity sequencingDino;

    /**
     * Makes the page of a screen. It reads the Edit data of the Sequencer in the client level.
     *
     * @param screen the frame that hosts the page
     * @param previews the turning animals of the screen
     */
    LegacyEditPage(SequencerScreen screen, LegacyEntityPreview previews) {
        this.screen = screen;
        this.menu = screen.getMenu();
        this.previews = previews;
        // Pre-existing client/server mixing: reads the block entity from the client level.
        this.dinoData =
                ((SequencerBlockEntity) Minecraft.getInstance().level.getBlockEntity(menu.pos()))
                        .getDinoData();
    }

    @Override
    public void init(int left, int top, boolean narrow) {
        this.left = left;
        this.top = top;
        dNASliders.clear();
        DNASlider dnaSliderMain =
                new DNASlider(
                        left + 10,
                        top,
                        85,
                        16,
                        Component.empty(),
                        Component.literal("%"),
                        0,
                        100,
                        0,
                        1,
                        0,
                        true,
                        (slider, value) -> {
                            calculatePercentageTotals(slider);
                        });

        dnaSliderMain.setConsumer((slider, selected) -> {
            if (selected) {
                entityList.clearButtons();
                if (menu.storageSlot.getItem().has(DataComponentInit.DISK_STORAGE.get())) {
                    // read only: component values are shared between stack copies
                    DriveData storage = DriveData.fromStack(menu.storageSlot.getItem());
                    storage.ids()
                            .forEach(key -> {
                                DNAData dnaData = LegacySequencerHelpers.legacySample(storage, key);
                                if (BuiltInRegistries.ENTITY_TYPE
                                        .getKey(dnaData.getEntityType())
                                        .getNamespace()
                                        .equals(Constants.MODID)) {
                                    EntityWidget entityWidget =
                                            new EntityWidget(
                                                    left + 233,
                                                    top + 25,
                                                    107,
                                                    20,
                                                    dnaData,
                                                    (button, selected2) -> {
                                                        slider.setEntityType(
                                                                dnaData.getEntityType());
                                                        slider.setDNAData(dnaData);
                                                        dinoData.setBaseDino(
                                                                dnaData.getEntityType());
                                                        sequencingDino =
                                                                (LivingEntity)
                                                                        previews.createPreview(
                                                                                dnaData
                                                                                        .getEntityType());
                                                        entityList
                                                                .children()
                                                                .forEach(child -> {
                                                                    EntityWidget entityWidget1 =
                                                                            (EntityWidget) child;
                                                                    if (button != entityWidget1) {
                                                                        entityWidget1.setSelected(
                                                                                false);
                                                                    }
                                                                });
                                                    });
                                    if (dnaData.getEntityType() == slider.getEntityType()) {
                                        entityWidget.setSelected(true);
                                    }
                                    entityList.addButton(entityWidget, true, 0);
                                }
                            });
                }
            }
            dNASliders.forEach(slider1 -> {
                if (slider1 != slider) {
                    slider1.setSelected(false);
                }
            });
        });
        dnaSliderMain.setValidator((slider, oldValue, newValue) -> {
            double current = getCurrentDNAPercent() / 100d;
            double max = ((DNASlider) slider).maxDNA();
            double valueChange = newValue - oldValue;
            if (current + valueChange > max) {
                return false;
            }
            return true;
        });
        DNASlider.OnClick onClick =
                (slider, selected) -> {
                    if (selected) {
                        entityList.clearButtons();
                        if (menu.storageSlot.getItem().has(DataComponentInit.DISK_STORAGE.get())) {
                            // read only: component values are shared between stack copies
                            DriveData storage = DriveData.fromStack(menu.storageSlot.getItem());
                            storage.ids()
                                    .forEach(key -> {
                                        DNAData dnaData =
                                                LegacySequencerHelpers.legacySample(storage, key);
                                        if (!BuiltInRegistries.ENTITY_TYPE
                                                .getKey(dnaData.getEntityType())
                                                .getNamespace()
                                                .equals(Constants.MODID)) {
                                            EntityWidget entityWidget =
                                                    new EntityWidget(
                                                            left + 233,
                                                            top + 25,
                                                            107,
                                                            20,
                                                            dnaData,
                                                            (button, selected2) -> {
                                                                slider.setEntityType(
                                                                        dnaData.getEntityType());
                                                                slider.setDNAData(dnaData);
                                                                entityList
                                                                        .children()
                                                                        .forEach(child -> {
                                                                            EntityWidget
                                                                                    entityWidget1 =
                                                                                            (EntityWidget)
                                                                                                    child;
                                                                            if (button
                                                                                    != entityWidget1) {
                                                                                entityWidget1
                                                                                        .setSelected(
                                                                                                false);
                                                                            }
                                                                        });
                                                            });
                                            if (dnaData.getEntityType() == slider.getEntityType()) {
                                                entityWidget.setSelected(true);
                                            }
                                            entityList.addButton(entityWidget, true, 0);
                                        }
                                    });
                        }
                    }
                    dNASliders.forEach(slider1 -> {
                        if (slider1 != slider) {
                            slider1.setSelected(false);
                        }
                    });
                };

        DNASlider.Validator validator =
                (slider, oldValue, newValue) -> {
                    if ((getCurrentDNAPercent() / 100d)
                                    + NublarMath.round(newValue, 2)
                                    - NublarMath.round(oldValue, 2)
                            > 1) {
                        return false;
                    }
                    return !(newValue > ((DNASlider) slider).maxDNA());
                };
        dNASliders.add(dnaSliderMain);
        // The eight secondary sliders were byte-identical copy-paste; built in a loop instead.
        for (int i = 0; i < SUB_SLIDER_COUNT; i++) {
            DNASlider subSlider =
                    new DNASlider(
                            left + 10,
                            top,
                            85,
                            16,
                            Component.empty(),
                            Component.literal("%"),
                            0,
                            50,
                            0,
                            1,
                            0,
                            true,
                            (slider, value) -> calculatePercentageTotals(slider));
            dNASliders.add(subSlider);
            subSlider.setConsumer(onClick);
            subSlider.setValidator(validator);
        }
        dNASliders.forEach(screen::addPageWidget);
        entityList =
                new ScrollingButtonListWidget<>(
                        screen, left + 233, top + 25, 107, 98, Component.empty());
        int index = 0;
        int geneSize = GeneInit.GENES.getRegistrar().getIds().size();
        geneButtons.clear();
        List<Genes.Gene> geneList = GeneInit.getList();
        for (int ya = 0; ya < 20; ya++) {
            for (int xa = 0; xa < 4; xa++) {
                index = xa + (ya * 4);
                Genes.Gene gene = index < geneSize ? geneList.get(index) : null;
                GeneButton geneButton =
                        new GeneButton(this, left + 20 + (xa * 18), top + 30 + (ya * 7), gene);
                geneButton.active = (gene != null);
                geneButtons.add(geneButton);
                screen.addPageWidget(geneButton);
            }
        }
        slider =
                new GeneSlider(
                        left + 235,
                        top + 50,
                        100,
                        20,
                        Component.empty(),
                        Component.literal("%"),
                        -100,
                        100,
                        0,
                        true,
                        (slider, value) -> {
                            dinoData.setGeneValue(selectedGene, value);
                        });
        screen.addPageWidget((AbstractWidget) slider);
        screen.addPageWidget(entityList);
    }

    /** Switches between the Basic and the Advanced view on a click on their label. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (mouseX >= left + 15 && mouseX <= left + 83) {
            if (mouseY >= top + 9 && mouseY <= top + 18) {
                if (isAdvanced) {
                    disableAdvanced();
                    isAdvanced = false;
                    calculateSliders();
                } else {
                    enableAdvanced();
                }
            }
        }
        return false;
    }

    /** Sends the Edit data to the server after each release, as the old screen did. */
    @Override
    public void mouseReleased(MouseButtonEvent event) {
        sendUpdate(dinoData);
    }

    /** Chooses the Advanced view, which shows when the page shows next. */
    void chooseAdvanced() {
        isAdvanced = true;
    }

    private void enableAdvanced() {
        GeneTable table = GeneTable.current();
        unlockedBy = table;
        geneButtons.forEach(button -> {
            button.active = button.type != null;
            if (button.type != null) {
                List<EntityType<?>> donors = table.donors(button.type);
                double completion =
                        DriveData.fromStack(menu.storageSlot.getItem())
                                .geneCompletion(button.type, donors);
                button.active = completion >= button.type.requirement();
            }
        });
        isAdvanced = true;
        dNASliders.forEach(slider -> {
            slider.active = false;
        });
        entityList.active = false;
    }

    private void disableAdvanced() {
        unlockedBy = null;
        geneButtons.forEach(button -> {
            button.active = false;
            button.setSelected(false);
        });
        ((AbstractWidget) slider).active = false;
        ((AbstractWidget) slider).visible = false;
        selectedGene = null;
    }

    /** Unlocks the genes of the Advanced view again after a data pack reload. */
    @Override
    public void containerTick() {
        if (unlockedBy != null && unlockedBy != GeneTable.current()) {
            enableAdvanced();
        }
    }

    @Override
    public void onShown() {
        calculateSliders();
        if (isAdvanced) {
            enableAdvanced();
        } else {
            disableAdvanced();
        }
    }

    @Override
    public void onHidden() {
        dNASliders.forEach(slider -> slider.visible = false);
        disableAdvanced();
    }

    @Override
    public void extract(
            GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTicks) {
        renderEditScreen(guiGraphics);
        if (isAdvanced) {
            renderAdvancedEditScreen(guiGraphics, partialTicks, mouseX, mouseY);
        } else {
            renderBasicEditScreen(guiGraphics, partialTicks, mouseX, mouseY);
        }
    }

    private void renderEditScreen(GuiGraphicsExtractor guiGraphics) {
        LegacySequencerHelpers.drawBorder(
                guiGraphics, left + 105, top + 24, 222 - 106 + 2, 101, Constants.BORDER_COLOR, 1);
        guiGraphics.fill(left + 106, top + 25, left + 222, top + 123, 0xCF193B59);
        // With no DNA of the base dinosaur on the drive the old sample read gives a pig.
        if (sequencingDino instanceof Dinosaur dinosaur) {
            dinosaur.setDinoData(dinoData);
            // The dinosaur and the player share one texture and depth buffer, so they hide each
            // other
            // by depth as on 1.20.1 (P75). The box is the 1.20.1 scissor window; the player is 10
            // units
            // nearer, as 1.20.1 moved it.
            previews.extractEntityGroup(
                    new GuiEntityGroupRenderState(
                            List.of(
                                    new GuiEntityGroupRenderState.Entry(
                                            previews.renderState(sequencingDino),
                                            left + 105 + 55,
                                            top + 25 + 90,
                                            0,
                                            new Quaternionf().rotateZ((float) Math.PI).rotateY(90)),
                                    new GuiEntityGroupRenderState.Entry(
                                            previews.renderState(Minecraft.getInstance().player),
                                            left + 105 + 70 + 5,
                                            top + 25 + 90 + 2,
                                            10,
                                            new Quaternionf()
                                                    .rotateZ((float) Math.PI)
                                                    .rotateY(135))),
                            left + 105,
                            top + 25,
                            left + 222,
                            top + 123,
                            18));
        }
        guiGraphics.fill(left + 106, top + 136, left + 339, top + 176, 0xCF0F2234);
        LegacySequencerHelpers.drawBorder(
                guiGraphics, left + 105, top + 135, 339 - 106 + 2, 42, Constants.BORDER_COLOR, 1);
        guiGraphics.blit(
                RenderPipelines.GUI_TEXTURED,
                EDIT,
                left,
                top,
                0,
                0,
                351,
                199,
                351,
                199,
                screen.pageArtColour());
    }

    private void renderBasicEditScreen(
            GuiGraphicsExtractor guiGraphics, float partialTicks, int mouseX, int mouseY) {
        LegacySequencerHelpers.drawBorder(
                guiGraphics, left + 232, top + 24, 109, 100, Constants.BORDER_COLOR, 1);
        guiGraphics.fill(left + 233, top + 25, left + 340, top + 123, 0xCF0F2234);
        dNASliders.forEach(dnaSlider ->
                dnaSlider.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks));
        entityList.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        guiGraphics.centeredText(
                screen.getFont(), Component.literal("Advanced"), left + 49, top + 10, 0xFFFFFFFF);
    }

    private void renderAdvancedEditScreen(
            GuiGraphicsExtractor guiGraphics, float partialTicks, int mouseX, int mouseY) {
        geneButtons.forEach(geneButton ->
                geneButton.extractRenderState(guiGraphics, mouseX, mouseY, partialTicks));
        guiGraphics.centeredText(
                screen.getFont(), Component.literal("Basic"), left + 49, top + 10, 0xFFFFFFFF);
        if (selectedGene != null) {
            guiGraphics.centeredText(
                    screen.getFont(), selectedGene.getTooltip(), left + 285, top + 25, 0xFFFFFFFF);
            ((AbstractWidget) slider).extractRenderState(guiGraphics, mouseX, mouseY, partialTicks);
        }
    }

    private void calculatePercentageTotals(NGLSlider slider) {
        if (dNASliders.get(0).getValue() == 100 && slider != dNASliders.get(0)) {
            slider.setValue(0, true);
            return;
        }
        int currentDNAPercent = getCurrentDNAPercent();
        boolean greaterThan100 = currentDNAPercent > 100;
        while (greaterThan100) {
            if (alreadyChanged.size() >= dNASliders.size() - 2) {
                alreadyChanged.clear();
            }
            for (int i = 1; i < dNASliders.size(); i++) {
                DNASlider dNASlider = dNASliders.get(i);
                if (alreadyChanged.contains(dNASlider)) {
                    continue;
                }
                currentDNAPercent = getCurrentDNAPercent();
                greaterThan100 = currentDNAPercent > 100;
                if (!greaterThan100) {
                    break;
                }
                dNASlider.setValue(dNASlider.getValue() - 1, true);
                alreadyChanged.add(dNASlider);
            }
            greaterThan100 = getCurrentDNAPercent() > 100;
        }
        dinoData.addEntity(((DNASlider) slider).getDnaData().getEntityInfo(), slider.getValue());
    }

    private int getCurrentDNAPercent() {
        return (int) dNASliders.stream().mapToDouble(DNASlider::getValue).sum();
    }

    /**
     * Returns how many sliders the Basic view shows for the DNA of the base dinosaur: 3 at 50 %, 9
     * at 100 %, and fewer below 50 %. The first slider picks the base dinosaur and always shows.
     *
     * @param dnaFraction the DNA of the base dinosaur on the drive, 0 to 1; 0 for none
     */
    static int sliderCount(double dnaFraction) {
        return Math.max(1, Mth.floor((dnaFraction - 0.5d) / (0.5 / 6)) + 3);
    }

    private void calculateSliders() {
        activeSliders = 3;
        if (dinoData.getBaseDino() != EntityTypes.PIG) {
            DNASlider slider = dNASliders.get(0);
            ItemStack stack = menu.storageSlot.getItem();
            if (stack.has(DataComponentInit.DISK_STORAGE.get())) {
                // read only: component values are shared between stack copies
                DNAData data =
                        LegacySequencerHelpers.legacySample(
                                DriveData.fromStack(stack),
                                DNAData.createStorageKey(dinoData.getBaseDino(), null));
                slider.setDNAData(data);
                double value =
                        dinoData.getEntityPercentage(
                                new DinoData.EntityInfo(dinoData.getBaseDino(), null));
                slider.setValue(value, true);
                slider.setEntityType(dinoData.getBaseDino());
                slider.active = true;
                sequencingDino = (LivingEntity) previews.createPreview(data.getEntityType());
                activeSliders = sliderCount(data.getDnaPercentage());
            }
        }
        int yOffset = (int) ((activeSliders / 2f) * 18f) - 3;
        int startY = top + (HEIGHT / 2) - yOffset;
        entityList.active = true;
        for (int i = 0; i < dNASliders.size(); i++) {
            dNASliders.get(i).visible = i < activeSliders;
            dNASliders.get(i).setY(startY);
            startY += 18;
            dNASliders.get(i).active = true;
        }

        for (Map.Entry<DinoData.EntityInfo, Double> entry :
                dinoData.getEntityPercentages().entrySet()) {
            if (entry.getKey().type() != dinoData.getBaseDino()) {
                boolean shouldAdd = true;
                for (DNASlider slider : dNASliders) {
                    if (slider.getEntityType() == entry.getKey().type()) {
                        shouldAdd = false;
                    }
                    if (slider.getEntityType() == null && shouldAdd) {
                        slider.setEntityType(entry.getKey().type());
                        slider.setValue(entry.getValue(), true);
                        // read only: component values are shared between stack copies
                        String id =
                                DNAData.createStorageKey(
                                        entry.getKey().type(), entry.getKey().variant());
                        DriveData drive = DriveData.fromStack(menu.storageSlot.getItem());
                        DNAData data = LegacySequencerHelpers.legacySample(drive, id);
                        slider.setDNAData(data);
                        slider.active = true;
                        shouldAdd = false;
                    }
                }
            }
        }
    }

    @Override
    public int leftPos() {
        return left;
    }

    @Override
    public int topPos() {
        return top;
    }

    @Override
    public DinoData dinoData() {
        return dinoData;
    }

    @Override
    public void sendUpdate(DinoData data) {
        screen.sendUpdate(data);
    }

    @Override
    public List<GeneButton> geneButtons() {
        return geneButtons;
    }

    @Override
    public void selectGene(Genes.@Nullable Gene gene) {
        selectedGene = gene;
    }

    @Override
    public GeneHolder geneControl() {
        return slider;
    }

    @Override
    public void replaceGeneControl(GeneHolder control) {
        screen.removePageWidget((AbstractWidget) slider);
        slider = control;
        screen.addPageRenderable((AbstractWidget) control);
    }
}
