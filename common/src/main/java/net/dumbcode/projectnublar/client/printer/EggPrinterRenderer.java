package net.dumbcode.projectnublar.client.printer;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.client.machine.MachineDyeTint;
import net.dumbcode.projectnublar.client.machine.MachineLook;
import net.dumbcode.projectnublar.client.machine.MachineRenderer;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.printer.rule.PrinterFrame;
import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/** The installed printer parts and the egg on the moving platform. Client render thread only. */
public final class EggPrinterRenderer extends MachineRenderer<EggPrinterBlockEntity> {
    static final MachineLook LOOK =
            new MachineLook(
                    Constants.modLoc("block/egg_printer"),
                    Constants.modLoc("textures/block/egg_printer.png"),
                    Constants.modLoc("textures/block/egg_printer_dark.png"),
                    EggPrinterShades.glowMask(null));
    static final Identifier LIGHTS_OFF =
            Constants.modLoc("textures/block/egg_printer_lights_off.png");
    static final Identifier DYE_MASK = Constants.modLoc("textures/block/egg_printer_dye_mask.png");
    static final Identifier GLASS_MASK =
            Constants.modLoc("textures/block/egg_printer_glass_mask.png");
    private static final float UNLIT_SHADE = 0.835F;

    private final ItemModelResolver itemModelResolver;
    private final RestDraw ghost = this::submitGhost;

    /** Uses the shared renderer for the two-cell model. */
    public EggPrinterRenderer(BlockEntityRendererProvider.Context context) {
        super(context, LOOK, DYE_MASK);
        itemModelResolver = context.itemModelResolver();
    }

    static int bodyColour(@Nullable DyeColor dye, boolean darkTexture) {
        return MachineDyeTint.bodyTint(dye, darkTexture, UNLIT_SHADE);
    }

    static int windowColour(MachineDye dye) {
        return MachineDyeTint.glassTint(dye.glass());
    }

    /** Leaves the lamps unlit under the glow during a power change. */
    @Override
    protected Identifier lightsOffTexture() {
        return LIGHTS_OFF;
    }

    /** Darkens the body dye with the shell. */
    @Override
    protected int tintColour(DyeColor dye, boolean darkTexture) {
        return bodyColour(dye, darkTexture);
    }

    /** Selects the clear parts of the three panes. */
    @Override
    protected Identifier glassMask() {
        return GLASS_MASK;
    }

    /** Keeps the glass translucent and independent of the shell colour. */
    @Override
    protected int glassColour(EggPrinterBlockEntity machine) {
        return windowColour(machine.dye());
    }

    /** Changes the shade of lights that would blend into the dyed shell. */
    @Override
    protected List<Identifier> shadeOverlays(EggPrinterBlockEntity machine, boolean darkTexture) {
        return EggPrinterShades.overlays(shellPaint(machine), darkTexture);
    }

    /** Returns the dye around the lights: that of the Body. Only a green lamp is on the base. */
    private static @Nullable DyeColor shellPaint(EggPrinterBlockEntity machine) {
        return machine.dye().body(EggPrinterMachine.BODY);
    }

    /** Gives every light one glow in the colour of its overlay. */
    @Override
    protected Identifier glowMask(EggPrinterBlockEntity machine) {
        return EggPrinterShades.glowMask(shellPaint(machine));
    }

    @Override
    protected ScreenState createScreenState() {
        return new PrinterView();
    }

    @Override
    protected void addHiddenBones(
            EggPrinterBlockEntity machine, int partsMask, Set<String> hidden) {
        hidden.add("Egg");
        if ((partsMask & (1 << EggPrinterMachine.BODY)) == 0) {
            hidden.add("Door");
        }
    }

    @Override
    protected void addPoseData(
            EggPrinterBlockEntity machine, BlockEntityRenderState renderState, float partialTick) {
        PrinterView view = (PrinterView) renderState.getGeckolibData(SCREEN_STATE);
        var level = machine.getLevel();
        double now = level == null ? partialTick : ClientClock.now(level, partialTick);
        long gameTime = (long) now;
        float part = ClientClock.part(now);
        view.platform.sample(machine, gameTime, part);
        view.screens.sample(
                machine.isPowered(),
                machine.eggShow(),
                machine.clock(EggPrinterMachine.PRINT_TASK),
                shellPaint(machine),
                gameTime,
                part);
    }

    /** Draws the two front panels only during a print. */
    @Override
    protected void submitScreenLayer(
            RenderPassInfo<BlockEntityRenderState> pass,
            SubmitNodeCollector tasks,
            ScreenState screens) {
        ((PrinterView) screens).screens.submit(pass, tasks, SCREEN_ORDER, screens.housingLight());
    }

    @Override
    protected void poseBones(RenderPassInfo<BlockEntityRenderState> pass, BoneSnapshots snapshots) {
        PrinterView view = (PrinterView) pass.getGeckolibData(SCREEN_STATE);
        PrinterFrame frame = view.platform.prepare(itemModelResolver);
        if (frame.dropPx != 0) {
            BoneSnapshot panel = snapshots.get("Panel").orElse(null);
            if (panel != null) {
                panel.setTranslateY(-frame.dropPx);
            }
        }
        if (frame.needleXPx != 0) {
            BoneSnapshot needle = snapshots.get("needle").orElse(null);
            if (needle != null) {
                // GeckoLib mirrors X when it applies the translation.
                needle.setTranslateX(frame.needleXPx);
            }
        }
        if (frame.railZPx != 0) {
            BoneSnapshot rail = snapshots.get("rail").orElse(null);
            if (rail != null) {
                rail.setTranslateZ(frame.railZPx);
            }
        }
        if (frame.lidDegrees != 0) {
            BoneSnapshot door = snapshots.get("Door").orElse(null);
            if (door != null) {
                // The front edge is on the negative Z side of the hinge.
                door.setRotX(door.getRotX() + frame.lidDegrees * Mth.DEG_TO_RAD);
            }
        }
    }

    @Override
    protected void submitInside(
            RenderPassInfo<BlockEntityRenderState> pass, SubmitNodeCollector tasks) {
        PrinterView view = (PrinterView) pass.getGeckolibData(SCREEN_STATE);
        view.platform.submitInside(
                itemModelResolver, pass.poseStack(), tasks, INSIDE_ORDER, pass.packedLight());
    }

    /** Keeps the ghost in view when the block draws the shell or the model is too far to move. */
    @Override
    protected @Nullable RestDraw restDraw(EggPrinterBlockEntity machine) {
        return EggOnPlatform.drawing(machine.eggShow(), 0, machine.isAssembled())
                        == EggOnPlatform.Drawing.GHOST
                ? ghost
                : null;
    }

    private void submitGhost(
            ScreenState screens,
            Direction facing,
            PoseStack poses,
            SubmitNodeCollector tasks,
            int light) {
        PrinterView view = (PrinterView) screens;
        view.platform.submitAtRest(itemModelResolver, facing, poses, tasks, INSIDE_ORDER, light);
    }

    private static final class PrinterView extends ScreenState {
        private final EggOnPlatform platform = new EggOnPlatform();
        private final EggPrinterScreens screens = new EggPrinterScreens(this);
    }
}
