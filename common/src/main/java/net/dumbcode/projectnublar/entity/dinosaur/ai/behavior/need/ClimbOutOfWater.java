package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.LedgeSwimmer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.pathfinder.Path;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import org.jetbrains.annotations.Nullable;

/**
 * A swimmer with no path goes to a dry ledge and climbs out (D384): it looks for the nearest ledge
 * and walks the path onto it. The move control does the climb, as on each path that goes over a
 * ledge ({@link LedgeSwimmer}).
 *
 * <p>Cost: a swimmer searches at most once in {@value #SEARCH_TICKS} ticks, and not while it is on
 * its way. A search reads the blocks round the animal and looks for a path 1 to 6 times. The
 * searches are spread over the ticks by the entity id, so {@value #SEARCH_TICKS} animals that fall
 * in together make about one search per tick. A search that is refused, because too many animals
 * want a path now, goes on in the next tick.
 *
 * @param <E> the animal
 */
public class ClimbOutOfWater<E extends Dinosaur> extends ExtendedBehaviour<E> {
    /** The ticks that an animal swims before it looks for a ledge (start value). */
    private static final int SWIM_TICKS = 20;

    /** An animal that is not out of the water after this time looks for no other ledge. */
    private static final int RUN_TICKS = 600;

    /** The wait after an animal gave up (start value). */
    private static final int WAIT_TICKS = 200;

    /** The ticks from one search for a ledge to the next (start value). */
    private static final int SEARCH_TICKS = 100;

    private static final double SPEED = 1.0;

    private long endTime;

    /** Whether the last search was refused: then the next tick asks again. */
    private boolean wasRefused;

    /** The end of the path that this behaviour walks, {@code null} for none. */
    private @Nullable BlockPos goal;

    /** Creates the behaviour of one animal. */
    public ClimbOutOfWater() {
        // It ends by shouldKeepRunning, which also tells the cooldown why.
        this.noTimeout();
        this.cooldownFor(animal -> this.gaveUp(animal) ? WAIT_TICKS : 0);
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return Set.of();
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E animal) {
        return swimTicks(animal) >= SWIM_TICKS && !animal.getNavigation().isInProgress();
    }

    @Override
    protected void start(E animal) {
        this.endTime = animal.level().getGameTime() + RUN_TICKS;
    }

    /** It goes on while its own path is in progress, and ends for a walk of another behaviour. */
    @Override
    protected boolean shouldKeepRunning(E animal) {
        return swimTicks(animal) > 0
                && !this.gaveUp(animal)
                && (!animal.getNavigation().isInProgress() || this.isOnItsWay(animal));
    }

    @Override
    protected void tick(E animal) {
        PathNavigation navigation = animal.getNavigation();
        boolean isSearchTick = (animal.level().getGameTime() + animal.getId()) % SEARCH_TICKS == 0;
        if (!(isSearchTick || this.wasRefused)
                || navigation.isInProgress()
                || !(animal.getMoveControl() instanceof LedgeSwimmer swimmer)) {
            return;
        }
        Path path = swimmer.findPathToLedge();
        this.wasRefused = path == null && SearchControl.isRefused(animal);
        if (path != null) {
            this.goal = path.getTarget();
            navigation.moveTo(path, SPEED);
        }
    }

    /**
     * A path in progress stays: an animal that is out does not stop on the edge, and one that gives
     * up on its way still gets there when no other walk begins.
     */
    @Override
    protected void stop(E animal) {
        this.goal = null;
        this.wasRefused = false;
    }

    /** The navigation can plan the same way again, so the path is known by its goal. */
    private boolean isOnItsWay(E animal) {
        PathNavigation navigation = animal.getNavigation();
        return navigation.isInProgress() && navigation.getPath().getTarget().equals(this.goal);
    }

    private static int swimTicks(Dinosaur animal) {
        return animal.getMoveControl() instanceof LedgeSwimmer swimmer ? swimmer.swimTicks() : 0;
    }

    private boolean gaveUp(E animal) {
        return animal.level().getGameTime() >= this.endTime;
    }
}
