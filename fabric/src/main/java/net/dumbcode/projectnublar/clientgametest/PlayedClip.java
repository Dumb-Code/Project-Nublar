package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationTimeline;
import com.geckolib.cache.GeckoLibResources;
import com.geckolib.cache.animation.Animation;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * A clip that an animal plays now, as GeckoLib has it. Client thread only.
 *
 * @param clip the clip: the same object as in the loaded animation file, also in a blend
 * @param seconds how long it plays, its blend included; a clip that starts has 0
 */
record PlayedClip(Animation clip, double seconds) {
    /** The main idle clip. */
    static final String IDLE = "misc.idle";

    private static final Identifier[] NO_OTHER_FILES = {};

    /**
     * Returns the clip of this name that a manager plays, or null for none.
     *
     * @param manager the clips of one animal
     */
    static @Nullable PlayedClip of(AnimatableManager<?> manager, String name) {
        for (AnimationController<?> controller : manager.getAnimationControllers().values()) {
            AnimationTimeline timeline = controller.getTimeline();
            if (controller.getPlayState() != PlayState.CONTINUE || timeline == null) {
                continue;
            }
            double time = controller.getCurrentTimelineTime();
            Animation clip = timeline.getAnimationStage(time).animation();
            if (clip.name().equals(name)) {
                return new PlayedClip(clip, time);
            }
        }
        return null;
    }

    /** Returns whether the clip is the one of the animation file of a model. */
    boolean isOf(String model) {
        return this.clip == inFile(model, this.clip.name());
    }

    /** Returns a clip of the animation file of a model. */
    static Animation inFile(String model, String name) {
        Identifier file = Constants.modLoc("entity/" + model);
        Animation clip =
                GeckoLibResources.getBakedAnimations().getAnimation(file, NO_OTHER_FILES, name);
        require(clip != null, file + " has no clip " + name);
        return clip;
    }
}
