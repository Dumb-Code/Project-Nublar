package net.dumbcode.projectnublar.client.printer;

import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.client.machine.MachineLook;
import net.dumbcode.projectnublar.client.machine.MachineRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Draws the installed printer parts. The door belongs to the body. */
public final class EggPrinterRenderer extends MachineRenderer<EggPrinterBlockEntity> {
    private static final MachineLook LOOK =
            new MachineLook(
                    Constants.modLoc("block/egg_printer"),
                    Constants.modLoc("textures/block/egg_printer.png"),
                    null,
                    null);

    /** Uses the shared renderer for the two-cell model. */
    public EggPrinterRenderer(BlockEntityRendererProvider.Context context) {
        super(context, LOOK);
    }

    @Override
    protected void addHiddenBones(EggPrinterBlockEntity machine, Set<String> hidden) {
        hidden.add("Egg");
        if ((machine.partsMask() & (1 << EggPrinterMachine.BODY)) == 0) {
            hidden.add("Door");
        }
    }
}
