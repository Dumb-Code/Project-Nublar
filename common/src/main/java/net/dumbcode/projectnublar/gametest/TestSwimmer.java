package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need.SeekBank;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.Level;
import net.tslat.smartbrainlib.api.core.behaviour.base.GroupBehaviour;
import net.tslat.smartbrainlib.api.core.sensor.ExtendedSensor;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * A Velociraptor with no sensors that has only the behaviours that run all the time and the walks
 * to water and food, or only the way to the bank. Nothing else is in its rungs: it does not drink,
 * eat, rest or stroll. It notes the tick of each start of the way to the bank.
 */
final class TestSwimmer extends CarnivoreDinosaur {
    private static final EntityDimensions BOX = EntityDimensions.scalable(0.67F, 2.1F);

    final List<Long> searches = new ArrayList<>();

    /** The constructor of an animal asks for its behaviours, before a field is set. */
    private static boolean isOnlySeeking;

    private TestSwimmer(Level level) {
        super(EntityInit.VELOCIRAPTOR.get(), level, 1);
    }

    static TestSwimmer onlySeeking(GameTestHelper helper) {
        isOnlySeeking = true;
        return new TestSwimmer(helper.getLevel());
    }

    static TestSwimmer withNeeds(GameTestHelper helper) {
        isOnlySeeking = false;
        return new TestSwimmer(helper.getLevel());
    }

    @Override
    public void setSeeksBank(boolean seeks) {
        super.setSeeksBank(seeks);
        if (seeks) {
            this.searches.add(this.level().getGameTime());
        }
    }

    @Override
    public List<? extends ExtendedSensor<? extends Dinosaur>> getSensors(Dinosaur owner) {
        return List.of();
    }

    @Override
    public List<? extends BehaviorControl<?>> getAlwaysRunningBehaviours(Dinosaur owner) {
        List<? extends BehaviorControl<?>> all = super.getAlwaysRunningBehaviours(owner);
        return isOnlySeeking ? all.stream().filter(SeekBank.class::isInstance).toList() : all;
    }

    @Override
    public List<? extends BehaviorControl<?>> getIdleBehaviours(Dinosaur owner) {
        return List.of();
    }

    /** Of the feed rung it has the three walks. The drink, the meals and the climb are a group. */
    @Override
    protected List<BehaviorControl<? super Dinosaur>> rungBehaviours(Activity activity) {
        if (isOnlySeeking) {
            return List.of();
        }
        List<BehaviorControl<? super Dinosaur>> walks =
                new ArrayList<>(super.rungBehaviours(activity));
        walks.removeIf(GroupBehaviour.class::isInstance);
        return walks;
    }

    @Override
    public float adultScaleOffset() {
        return 0.6F;
    }

    @Override
    public EntityDimensions correctedBaseBox() {
        return BOX;
    }

    @Override
    public EntityDimensions modelBounds() {
        return EntityDimensions.scalable(10.35F, 3.49F);
    }

    // What any animal can want.

    static void hunt(Dinosaur hunter, LivingEntity prey) {
        makeHungry(hunter);
        BrainUtil.setMemory(hunter, MemoryModuleTypeInit.HUNTING.get(), true);
        BrainUtil.setMemory(hunter, MemoryModuleType.ATTACK_TARGET, prey);
    }

    static void forgetHunt(Dinosaur hunter) {
        BrainUtil.clearMemory(hunter, MemoryModuleTypeInit.HUNTING.get());
        BrainUtil.clearMemory(hunter, MemoryModuleType.ATTACK_TARGET);
    }

    /** An animal that is not hungry forgets its hunt. */
    static void makeHungry(Dinosaur animal) {
        DinoNeedsUtils.setCurrentHunger(animal, 0.5F * DinoNeedsUtils.getMaxHunger(animal));
    }

    static void makeThirsty(Dinosaur animal, BlockPos water) {
        DinoNeedsUtils.setCurrentThirst(animal, 0.5F * DinoNeedsUtils.getMaxThirst(animal));
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.HAS_FOUND_WATER.get(), water);
    }

    static boolean walksTo(Dinosaur animal, BlockPos goal) {
        WalkTarget walk = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        return walk != null && walk.getTarget().currentBlockPosition().equals(goal);
    }

    static boolean walksAfter(Dinosaur calf, Dinosaur parent) {
        WalkTarget walk = BrainUtil.getMemory(calf, MemoryModuleType.WALK_TARGET);
        return walk != null
                && walk.getTarget() instanceof EntityTracker tracker
                && tracker.getEntity() == parent;
    }
}
