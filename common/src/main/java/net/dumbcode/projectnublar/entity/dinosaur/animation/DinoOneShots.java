package net.dumbcode.projectnublar.entity.dinosaur.animation;

import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoAnimationLengths;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.List;

/**
 * The server's one-shot animation triggers for one dinosaur (fix P10). The current action goes to the client in
 * the synced byte {@link Dinosaur#ONE_SHOT}; the server clears it after the animation length.
 * <p>
 * <b>Startled</b>: a survival or adventure player, a hostile mob, or a carnivore dinosaur comes within
 * {@link StartleWatch#RADIUS} ({@link StartleWatch}: an approach, not a standing neighbour). It reads the brain's
 * nearby-entity memory, not the world. Not while attacking, dead or resting.
 * <p>
 * A one-shot does not stop movement.
 */
public final class DinoOneShots {
    private static final double STARTLE_RADIUS_SQR = StartleWatch.RADIUS * StartleWatch.RADIUS;

    private final Dinosaur dinosaur;
    private final OneShotState state = new OneShotState();
    private final StartleWatch startle = new StartleWatch();

    public DinoOneShots(Dinosaur dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Once per server tick, dead or alive. */
    public void serverTick() {
        if (this.dinosaur.isDeadOrDying()) {
            if (this.state.current() != OneShotAction.NONE) {
                this.state.clear();
                sync();
            }
            return;
        }
        if (this.state.tick()) {
            sync();
        }
        if (this.dinosaur.tickCount % StartleWatch.CHECK_TICKS == 0) {
            checkStartle(this.dinosaur.level().getGameTime());
        }
    }

    /** Starts {@code action} for its animation length, if the model has the clip and no higher action plays. */
    private void start(OneShotAction action) {
        int ticks = action.lengthTicks(DinoAnimationLengths.lengthTicks(this.dinosaur.drawnModel(), action.choice()));
        if (this.state.start(action, ticks)) {
            sync();
        }
    }

    private void sync() {
        this.dinosaur.getEntityData().set(Dinosaur.ONE_SHOT, this.state.current().id());
    }

    private void checkStartle(long now) {
        Dinosaur dino = this.dinosaur;
        this.startle.beginCheck();
        List<LivingEntity> nearby = BrainUtil.getMemory(dino, MemoryModuleType.NEAREST_LIVING_ENTITIES);
        if (nearby != null) {
            for (LivingEntity other : nearby) {
                if (other.isAlive() && dino.distanceToSqr(other) < STARTLE_RADIUS_SQR && isThreat(other)) {
                    this.startle.inside(other.getId());
                }
            }
        }
        boolean allowed = !dino.isAttacking() && !BrainUtil.hasMemory(dino, MemoryModuleType.ATTACK_TARGET) && !resting(dino);
        if (this.startle.endCheck(now, allowed)) {
            start(OneShotAction.STARTLED);
        }
    }

    /** A survival or adventure player, a hostile mob, or a carnivore dinosaur. */
    private static boolean isThreat(LivingEntity other) {
        if (other instanceof Player player) {
            return !player.isCreative() && !player.isSpectator();
        }
        return other instanceof Enemy || other instanceof CarnivoreDinosaur;
    }

    /** Sitting down, resting or getting up. */
    private static boolean resting(Dinosaur dino) {
        return dino.isSitting() || dino.isResting() || dino.isRising()
                || BrainUtil.hasMemory(dino, MemoryModuleTypeInit.IS_RESTING.get());
    }
}
