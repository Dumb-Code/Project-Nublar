package net.dumbcode.projectnublar.entity.dinosaur;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public abstract class HerbivoreDinosaur extends Dinosaur {

    public HerbivoreDinosaur(EntityType<? extends HerbivoreDinosaur> $$0, Level $$1, int flinchAnimLength) {
        super($$0, $$1, flinchAnimLength);
    }

    /** A herbivore attacks only the animal that hurt it, and only if the base rule allows it. */
    @Override
    public boolean canTarget(LivingEntity target) {
        return super.canTarget(target) && this.getLastAttacker() == target;
    }
}
