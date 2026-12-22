package net.dumbcode.projectnublar.block.entity;

import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.item.ComputerChipItem;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.printer.rule.PrintRules;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.world.item.ItemStack;

/** One egg print. Ingredients stay in the machine until the last paid tick. */
final class PrintTask extends MachineTask {
    private final EggPrinterBlockEntity printer;

    PrintTask(EggPrinterBlockEntity printer) {
        super("task.projectnublar.egg_printer.print");
        this.printer = printer;
    }

    @Override
    protected int baseRunTimeTicks() {
        return PrintRules.runTicks(NublarConfig.printerMinutes(0));
    }

    @Override
    protected int runTimeTicks() {
        ItemStack chip = printer.getItem(EggPrinterMachine.SLOT_CHIP);
        if (chip.is(ItemInit.DEV_COMPUTER_CHIP.get())
                && chip.getItem() instanceof ComputerChipItem dev) {
            return Math.max(1, dev.getMaxPrintTime());
        }
        int tier = printer.tier(EggPrinterMachine.CHIP_UPGRADE);
        return PrintRules.runTicks(NublarConfig.printerMinutes(tier));
    }

    @Override
    protected boolean canRun() {
        return canRun(NublarConfig.printerBoneMealPerEgg());
    }

    private boolean canRun(int cost) {
        return PrintRules.canRun(printer.facts(cost));
    }

    @Override
    protected void finish() {
        // A config reload can change the cost even between the check and the deduction.
        int cost = NublarConfig.printerBoneMealPerEgg();
        if (!canRun(cost) || !printer.finishPrint(cost)) {
            endWithoutResult();
        }
        printer.refreshFacts(cost);
    }

    void restartPrint() {
        restart();
    }
}
