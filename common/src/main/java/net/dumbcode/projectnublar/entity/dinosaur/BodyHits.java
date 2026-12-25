package net.dumbcode.projectnublar.entity.dinosaur;

import it.unimi.dsi.fastutil.ints.Int2LongLinkedOpenHashMap;
import java.util.List;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What meets the body box of one dinosaur outside its movement box: the neck, the head and the
 * sides. It acts on the animal as if the animal were one entity with the whole body box, with its
 * damage, its push and its effects.
 *
 * <p>Vanilla gives most effects to a living entity only, and it finds one by its own box alone. So
 * a {@link DinosaurPart} hands each projectile to its animal. What a part never hears of, or cannot
 * hand on, is looked for here in each tick: a spin with Riptide, a cloud of a lingering potion, a
 * fishing hook on NeoForge and a spectator's camera.
 */
final class BodyHits {
    /** The answer to a projectile that the animal took already: nothing more happens to either. */
    static final ProjectileDeflection TAKEN = (projectile, entity, random) -> {};

    /** The arrows that are remembered, more than stick in one body in one moment. */
    private static final int ARROWS_KEPT = 16;

    /** Nothing hit at this game time. */
    private static final long NEVER = -1;

    /** How far a piercing arrow goes into the body, in blocks: it does not meet it again then. */
    private static final double INTO_BODY_BLOCKS = 0.05;

    /** Vanilla's ticks between two looks of a cloud for bodies ({@code AreaEffectCloud}). */
    private static final int CLOUD_TICKS = 5;

    /** Vanilla's bounce of a player who spins into a body ({@code checkAutoSpinAttack}). */
    private static final double SPIN_BOUNCE = -0.2;

    /** So far below a place vanilla still looks for the feet of a body, in blocks. */
    private static final double SEARCH_DOWN_BLOCKS = 4;

    private final Dinosaur animal;

    /** The game time at which each arrow hit, by its entity id, the oldest first. */
    private final Int2LongLinkedOpenHashMap arrows = new Int2LongLinkedOpenHashMap();

    /** The entity id of the last player who stabbed the animal with a spear, and the game time. */
    private int stabberId;

    private long stabTime = NEVER;

    /** The clouds in the body box at the last look. */
    private List<AreaEffectCloud> clouds = List.of();

    /** Creates the memory of an animal that nothing hit yet. */
    BodyHits(Dinosaur animal) {
        this.animal = animal;
        this.arrows.defaultReturnValue(NEVER);
    }

    // Projectiles.

    /**
     * Lets a projectile that met a part hit the animal: vanilla does the whole hit there. An area
     * effect, such as a splash potion, then finds the animal at its neck too. Both sides.
     *
     * @return what the part answers to the projectile
     */
    ProjectileDeflection takeAtPart(Projectile projectile) {
        EntityHitResult hit = new EntityHitResult(this.animal, projectile.position());
        Runnable act = () -> projectile.hitTargetOrDeflectSelf(hit);
        if (projectile instanceof AbstractThrownPotion && !projectile.level().isClientSide()) {
            this.withBodyBoxAt(projectile.getY(), act);
        } else {
            this.withBodyBox(act);
        }
        if (projectile instanceof AbstractArrow arrow
                && arrow.getPierceLevel() > 0
                && arrow.isAlive()) {
            // Vanilla ends the way of this tick here. From inside the part the next one goes on.
            Vec3 ahead = arrow.getDeltaMovement().normalize().scale(INTO_BODY_BLOCKS);
            arrow.setPos(arrow.position().add(ahead));
        }
        return TAKEN;
    }

    /**
     * Returns whether a projectile hits this animal for the first time, and remembers an arrow. The
     * box of the animal and its parts are more than one entity, but an arrow must meet one body: a
     * piercing one goes through it once and spends one of its hits, and one that does no damage
     * bounces off once.
     */
    boolean isNewHit(Projectile projectile) {
        if (!(projectile instanceof AbstractArrow arrow)) {
            return true;
        }
        long now = this.animal.level().getGameTime();
        long last = this.arrows.get(arrow.getId());
        if (last == now || last != NEVER && arrow.getPierceLevel() > 0) {
            return false;
        }
        if (last == NEVER && this.arrows.size() == ARROWS_KEPT) {
            this.arrows.removeFirstLong();
        }
        this.arrows.put(arrow.getId(), now);
        return true;
    }

    // Spears.

    /**
     * Returns whether an attack of a player is not a second stab of the same spear in this tick,
     * and remembers a stab. An attack with any other weapon is always new.
     */
    boolean isNewStab(Player player) {
        if (player.isUsingItem() || !player.getWeaponItem().has(DataComponents.PIERCING_WEAPON)) {
            return true;
        }
        long now = this.animal.level().getGameTime();
        if (this.stabTime == now && this.stabberId == player.getId()) {
            return false;
        }
        this.stabTime = now;
        this.stabberId = player.getId();
        return true;
    }

    // What a part cannot hand on.

    /** Server: call it once a tick, after the animal moved. */
    void tick(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (this.isPartOfAnimal(player.getCamera())) {
                // A spectator clicked a part, which never turns. He looks through the animal.
                player.setCamera(this.animal);
            }
            FishingHook hook = player.fishing;
            if (hook != null && this.isPartOfAnimal(hook.getHookedIn())) {
                // NeoForge's hook does not ask what it meets, so it holds the part until here.
                hook.hitTargetOrDeflectSelf(new EntityHitResult(this.animal, hook.position()));
            }
            if (player.isAutoSpinAttack() && this.isMetBySpin(player)) {
                this.takeSpin(player);
            }
        }
        if (this.animal.tickCount % CLOUD_TICKS == 0) {
            this.clouds =
                    level.getEntitiesOfClass(AreaEffectCloud.class, this.animal.bodyBoxInWorld());
        }
        for (AreaEffectCloud cloud : this.clouds) {
            if (this.isMissedBy(cloud)) {
                this.standIn(cloud);
            }
        }
    }

    private boolean isPartOfAnimal(@Nullable Entity entity) {
        return entity instanceof DinosaurPart part && part.getParent() == this.animal;
    }

    /** Whether the way of a player in this tick met the body, and vanilla does not see it. */
    private boolean isMetBySpin(ServerPlayer player) {
        AABB box = player.getBoundingBox();
        return !box.intersects(this.animal.getBoundingBox())
                && box.expandTowards(player.getKnownMovement().reverse())
                        .intersects(this.animal.bodyBoxInWorld());
    }

    private void takeSpin(ServerPlayer player) {
        player.attack(this.animal);
        player.setDeltaMovement(player.getKnownMovement().scale(SPIN_BOUNCE));
        // A client moves its player itself, so it must hear of the bounce.
        player.hurtMarked = true;
        // Vanilla ends the spin in the last tick of it, and that is the next one now.
        player.startAutoSpinAttack(1, 0F, player.getWeaponItem());
    }

    /** Whether a cloud lies in the body and looks for bodies now, but not at the movement box. */
    private boolean isMissedBy(AreaEffectCloud cloud) {
        AABB place = cloud.getBoundingBox();
        return cloud.tickCount % CLOUD_TICKS == 0
                && cloud.isAlive()
                && cloud.tickCount >= cloud.getWaitTime()
                && !place.intersects(this.animal.getBoundingBox())
                && place.intersects(this.animal.bodyBoxInWorld());
    }

    /**
     * Lets a cloud look for bodies once more, with the body box of this animal. The cloud knows
     * whom it met, so nobody gets its effect twice.
     */
    private void standIn(AreaEffectCloud cloud) {
        // The second tick must not make the cloud smaller.
        cloud.setRadius(cloud.getRadius() - cloud.getRadiusPerTick());
        this.withBodyBoxAt(cloud.getY(), cloud::tick);
    }

    /**
     * Runs one act of vanilla that looks for bodies at a height, as {@link #withBodyBox}. Vanilla
     * finds no entity whose feet are in a section of the world that ends more than a few blocks
     * below the place ({@link #SEARCH_DOWN_BLOCKS}). So for an act at a high neck the feet are at
     * that height meanwhile.
     */
    private void withBodyBoxAt(double y, Runnable act) {
        Vec3 feet = this.animal.position();
        if (SectionPos.posToSectionCoord(y - SEARCH_DOWN_BLOCKS)
                <= SectionPos.posToSectionCoord(feet.y)) {
            this.withBodyBox(act);
            return;
        }
        AABB body = this.animal.bodyBoxInWorld();
        Vec3 raised = new Vec3(feet.x, y, feet.z);
        this.animal.setPosRaw(raised.x, raised.y, raised.z);
        this.animal.setBoundingBox(body);
        try {
            act.run();
        } finally {
            Vec3 now = this.animal.position();
            this.animal.setPos(now.equals(raised) ? feet : now);
        }
    }

    /** Runs one act of vanilla in which this animal is as large as its body box. */
    private void withBodyBox(Runnable act) {
        this.animal.setBoundingBox(this.animal.bodyBoxInWorld());
        try {
            act.run();
        } finally {
            // Gives it the movement box again, at the place where the animal is now.
            this.animal.setPos(this.animal.position());
        }
    }
}
