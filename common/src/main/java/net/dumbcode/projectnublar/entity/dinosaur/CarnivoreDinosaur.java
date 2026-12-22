package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.data.CladeResolution;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;

public abstract class CarnivoreDinosaur extends Dinosaur {
    /** How many times its own threat score a starving hunter counts. */
    private static final float STARVING_RISK = 10F;

    public CarnivoreDinosaur(EntityType<? extends CarnivoreDinosaur> $$0, Level $$1, int flinchAnimLength) {
        super($$0, $$1, flinchAnimLength);

    }

    public boolean canHuntWithPack() {
        return this.hasGroup() && !this.isDinoBaby() && !this.isJuvanile();
    }

    /**
     * Returns whether a carnivore hunts this kind of living entity at all: no monster, no golem and
     * no armour stand. Every other living entity is possible prey, also one of another mod.
     */
    public static boolean isPreyKind(LivingEntity target) {
        return !(target instanceof Enemy
                || target instanceof AbstractGolem
                || target instanceof ArmorStand);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Only an adult hunts, and only possible prey ({@link #isPreyKind}) that is not too strong
     * ({@link #isStrongEnoughFor}). A hunter that does not starve also spares a player that it
     * trusts, its owner, and a target behind a fence. That last test reads each block between the
     * two, so it comes after all the others.
     */
    @Override
    public boolean canTarget(LivingEntity target) {
        if (!this.isAdult() || !isPreyKind(target) || !super.canTarget(target)) {
            return false;
        }
        if (this.getType() == target.getType() && !this.avoidsItsOwnSpecies(target)) {
            return false;
        }
        if (this.isFamily(target)) {
            return false;
        }
        if (target instanceof ServerPlayer player && this.getReputationForPlayer(player) > 50) {
            return DinoNeedsUtils.starving(this);
        }
        if (this.isTame() && this.getOwner() == target && !DinoNeedsUtils.starving(this)) {
            return false;
        }
        return this.isStrongEnoughFor(target)
                && (DinoNeedsUtils.starving(this)
                        || DinoNeedsUtils.isTargetInsideEnclosure(target, this));
    }

    /**
     * Whether the prey lists of this species name its own clade as one that it avoids. It then
     * hunts its own species when it starves, which the base rule has already asked. Every other
     * species never hunts its own.
     */
    private boolean avoidsItsOwnSpecies(LivingEntity target) {
        return PreyRules.verdict(this.getSpeciesData(), CladeResolution.cladeOf(target))
                == PreyRules.Verdict.AVOID;
    }

    /**
     * {@inheritDoc}
     *
     * <p>A carnivore is, while its threat score is at or above that of the target. A starving one
     * takes a greater risk: its own score counts ten times.
     */
    @Override
    public boolean isStrongEnoughFor(LivingEntity target) {
        float risk = DinoNeedsUtils.starving(this) ? STARVING_RISK : 1F;
        return DinoNeedsUtils.getThreatScore(this) * risk >= DinoNeedsUtils.getThreatScore(target);
    }
}
