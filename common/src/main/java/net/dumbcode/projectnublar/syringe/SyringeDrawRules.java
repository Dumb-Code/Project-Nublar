package net.dumbcode.projectnublar.syringe;

import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/** Supplies the syringe item with the current gene data and damage setting on the game thread. */
public final class SyringeDrawRules implements SyringeItem.DrawRules {
    private SyringeDrawRules() {}

    /** Installs the draw rules at loader startup, before the first interaction. */
    public static void install() {
        SyringeItem.installDrawRules(new SyringeDrawRules());
    }

    @Override
    public @Nullable EntityType<?> donorFor(EntityType<?> target) {
        return DonorRule.isDonor(target) ? DonorRule.donorType(target) : null;
    }

    @Override
    public double damage() {
        return NublarConfig.syringeDamage();
    }
}
