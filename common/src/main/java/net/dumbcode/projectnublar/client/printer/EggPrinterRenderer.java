package net.dumbcode.projectnublar.client.printer;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.client.machine.MachineLook;
import net.dumbcode.projectnublar.client.machine.MachineRenderer;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.printer.rule.PrinterFrame;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.util.Mth;

/** The installed printer parts and the egg on the moving platform. Client render thread only. */
public final class EggPrinterRenderer extends MachineRenderer<EggPrinterBlockEntity> {
    private static final MachineLook LOOK =
            new MachineLook(
                    Constants.modLoc("block/egg_printer"),
                    Constants.modLoc("textures/block/egg_printer.png"),
                    null,
                    null);

    private final ItemModelResolver itemModelResolver;

    /** Uses the shared renderer for the two-cell model. */
    public EggPrinterRenderer(BlockEntityRendererProvider.Context context) {
        super(context, LOOK);
        itemModelResolver = context.itemModelResolver();
    }

    @Override
    protected ScreenState createScreenState() {
        return new PrinterView();
    }

    @Override
    protected void addHiddenBones(EggPrinterBlockEntity machine, Set<String> hidden) {
        hidden.add("Egg");
        if ((machine.partsMask() & (1 << EggPrinterMachine.BODY)) == 0) {
            hidden.add("Door");
        }
    }

    @Override
    protected void addPoseData(
            EggPrinterBlockEntity machine, BlockEntityRenderState renderState, float partialTick) {
        PrinterView view = (PrinterView) renderState.getGeckolibData(SCREEN_STATE);
        var level = machine.getLevel();
        view.platform.sample(machine, level == null ? 0 : level.getGameTime(), partialTick);
    }

    @Override
    protected void poseBones(RenderPassInfo<BlockEntityRenderState> pass, BoneSnapshots snapshots) {
        PrinterView view = (PrinterView) pass.getGeckolibData(SCREEN_STATE);
        PrinterFrame frame = view.platform.frame;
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
        view.platform.submit(itemModelResolver, pass.poseStack(), tasks, pass.packedLight());
    }

    private static final class PrinterView extends ScreenState {
        private final EggOnPlatform platform = new EggOnPlatform();
    }
}
