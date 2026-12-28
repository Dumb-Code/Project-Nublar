package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.data.CladeResolution;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdNeeds;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.golem.AbstractGolem;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.tslat.smartbrainlib.util.BrainUtil;
import net.tslat.smartbrainlib.util.SensoryUtil;
import org.jetbrains.annotations.Nullable;

import java.util.List;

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
     * ({@link #isStrongEnoughFor}) and not behind a fence. It never hunts its family or its group. A
     * hunter that does not starve also spares a player that it trusts and its owner. The fence test
     * reads each block between the two, so it comes after all the others.
     */
    @Override
    public boolean canTarget(LivingEntity target) {
        if (!this.isAdult() || !isPreyKind(target) || !super.canTarget(target)) {
            return false;
        }
        if (this.getType() == target.getType() && !this.avoidsItsOwnSpecies(target)) {
            return false;
        }
        if (this.isFamily(target) || this.isGroupMate(target)) {
            return false;
        }
        if (target instanceof ServerPlayer player
                && this.getReputationForPlayer(player) > 50
                && !DinoNeedsUtils.starving(this)) {
            return false;
        }
        if (this.isTame() && this.getOwner() == target && !DinoNeedsUtils.starving(this)) {
            return false;
        }
        return this.isStrongEnoughFor(target)
                && DinoNeedsUtils.isTargetInsideEnclosure(target, this);
    }

    /** Whether a target is a member of this animal's own group. */
    private boolean isGroupMate(LivingEntity target) {
        if (!(target instanceof Dinosaur other)) {
            return false;
        }
        @Nullable DinoGroup group = GroupManager.groupOf(this);
        return group != null && GroupManager.groupOf(other) == group;
    }

    /**
     * Returns the members of this hunter's group that go for its prey too: each other adult within
     * its follow range that has no target, that nothing holds from a hunt, and that may hunt this
     * prey itself. A member that is not hungry is one of them: the pack hunts together. It makes an
     * entity query, so ask it only when a hunt starts.
     *
     * @param prey the prey of the hunt that starts
     */
    public List<Dinosaur> packFor(LivingEntity prey) {
        if (!this.hasGroup()) {
            return List.of();
        }
        AABB range = this.getBoundingBox().inflate(this.getAttributeValue(Attributes.FOLLOW_RANGE));
        return this.level()
                .getEntitiesOfClass(
                        Dinosaur.class, range, mate -> mate != this && this.isJoinedBy(mate, prey));
    }

    private boolean isJoinedBy(Dinosaur mate, LivingEntity prey) {
        return this.isGroupMate(mate)
                && SensoryUtil.isInFollowRange(this, mate)
                && mate.isAdult()
                && !BrainUtil.hasMemory(mate, MemoryModuleType.ATTACK_TARGET)
                && !mate.isHuntingBlocked()
                && !HerdNeeds.isDown(mate)
                && !mate.isInterrupted()
                && mate.isHuntTarget(prey);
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
