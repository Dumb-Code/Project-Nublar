package net.dumbcode.projectnublar.registry;

import dev.architectury.event.events.common.LifecycleEvent;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.DeferredSupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.schedule.Activity;

/**
 * Registers the brain activities of the dinosaurs that vanilla has no constant for. {@link
 * DinoActivity} holds the whole ladder, with the vanilla ones.
 *
 * <p>The name of an activity carries the mod's namespace. Vanilla compares activities by their
 * name, so a plain "hunt" would be equal to the "hunt" of another mod.
 */
public final class ActivityInit {
    private static final DeferredRegister<Activity> ACTIVITIES =
            DeferredRegister.create(Constants.MODID, Registries.ACTIVITY);

    /** It looks for prey and hunts it. */
    public static final DeferredSupplier<Activity> HUNT = register("hunt");

    /** It eats or drinks. */
    public static final DeferredSupplier<Activity> FEED = register("feed");

    /** It travels with its herd. */
    public static final DeferredSupplier<Activity> HERD_TRAVEL = register("herd_travel");

    /** It breeds. */
    public static final DeferredSupplier<Activity> BREED = register("breed");

    /** It does something with its group. */
    public static final DeferredSupplier<Activity> SOCIAL = register("social");

    private ActivityInit() {
        throw new AssertionError("No instances");
    }

    private static DeferredSupplier<Activity> register(String name) {
        return ACTIVITIES.register(name, () -> new Activity(Constants.modLoc(name).toString()));
    }

    /**
     * Registers the activities, and the two checks of the ladder for the common setup, which both
     * loaders run after the registries. A wrong ladder stops the start of the game there.
     */
    public static void loadClass() {
        ACTIVITIES.register();
        LifecycleEvent.SETUP.register(DinoActivity::checkTable);
        LifecycleEvent.SETUP.register(DinoActivity::checkActivities);
    }
}
