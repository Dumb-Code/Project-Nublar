package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.phys.AABB;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.util.EntityRetrievalUtil;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Forms groups and merges small ones.
 * <ul>
 *   <li>A groupless animal joins the nearest group of its species that has room. If there is none, it
 *       starts a group with the nearest groupless animal of its species. One that has just grown past half
 *       first tries the group of the adult that it followed, and until then nobody starts one with it. How
 *       many fit is asked anew at each join and each merge, so a changed species file counts for the groups
 *       that exist.</li>
 *   <li>A leader merges its group into a nearby group of its species if that group's leader outranks it
 *       and all its members fit. Only the lower-ranked leader acts, so two groups never swap back and forth.</li>
 *   <li>Followers do nothing here.</li>
 *   <li>A herd that is made again after a restart is left alone for its first ticks ({@link HerdReserve}).</li>
 * </ul>
 * Young animals, up to half grown, stay out of groups because they follow an adult ({@link CalfFollow},
 * {@link HerdYoung}). Tamed animals stay out because they follow their owner. A lab hatchling that is
 * alone stays out because it stays near its hatch place ({@link Dinosaur#isAlone}).
 * <p>
 * The behaviour scans for animals itself, and only for groupless animals and leaders. An always-on
 * sensor would scan for every follower too, every second, for nothing. The scan radius grows with body
 * width, so it measures roughly the same gap between bodies for a raptor and a sauropod.
 */
public class JoinGroup<E extends Dinosaur> extends ExtendedBehaviour<E> {

    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder();

    private double radius = 24D;

    public JoinGroup() {
        // Groupless animals look every 2 seconds. Groups look for a merge every 10 seconds.
        cooldownFor(entity -> GroupManager.groupOf(entity) == null ? 40 : 200);
    }

    /** Scan radius in blocks, before the body-width allowance. Default 24. */
    public JoinGroup<E> radius(double radius) {
        this.radius = radius;
        return this;
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E entity) {
        return canBeGrouped(entity);
    }

    @Override
    protected void start(E entity) {
        // Only an animal past half grown comes here, so its time as a young of a herd is over.
        DinoGroup raisedIn = HerdYoung.leaveAdult(entity);
        ServerLevel level = (ServerLevel) entity.level();
        GroupManager manager = GroupManager.of(level);
        DinoGroup own = manager.groupOf(entity.getUUID());
        long now = level.getGameTime();
        if (own != null && (!own.isLeader(entity.getUUID()) || own.reserve().isGathering(now))) {
            return;
        }

        double reach = this.radius + 2D * entity.spacingWidth();
        // From body to body: the hitbox, by which vanilla finds an animal, can be narrower.
        AABB range = entity.bodyBoxInWorld().inflate(reach);
        AABB search = range.inflate(HerdSpacing.BODY_BESIDE_HITBOX, 0D, HerdSpacing.BODY_BESIDE_HITBOX);
        List<Dinosaur> nearby = EntityRetrievalUtil.getEntities(level, search, Dinosaur.class,
                other -> other != entity && other.getType() == entity.getType() && canBeGrouped(other)
                        && other.bodyBoxInWorld().intersects(range));
        for (Dinosaur other : nearby) {
            if (manager.groupOf(other.getUUID()) == null) {
                // One that has not ticked since it loaded is no loner: its herd is the one that it saved.
                GroupManager.returnToHerd(other);
            }
        }
        nearby.sort(Comparator.comparingDouble(entity::distanceToSqr));

        DinoGroup.Roster roster = GroupManager.roster(level);
        if (own == null) {
            joinNearest(manager, roster, entity, raisedIn, nearby);
        } else if (own.isLeader(entity.getUUID())) {
            // Asked again: a member that came back in this step can have the lead now.
            mergeIntoStronger(manager, roster, entity, own, nearby);
        }
    }

    /** Joins a group, first the one to which the animal belonged as a young, or starts one. */
    private static void joinNearest(GroupManager manager, DinoGroup.Roster roster, Dinosaur entity,
                                    @Nullable DinoGroup raisedIn, List<Dinosaur> nearby) {
        Set<DinoGroup> tried = new HashSet<>();
        long now = entity.level().getGameTime();
        if (raisedIn != null && !raisedIn.reserve().isGathering(now) && isNear(manager, raisedIn, nearby)) {
            tried.add(raisedIn);
            if (manager.tryJoin(raisedIn, entity.getUUID(), roster)) {
                return;
            }
        }
        Dinosaur partner = null;
        for (Dinosaur other : nearby) {
            DinoGroup group = manager.groupOf(other.getUUID());
            if (group == null) {
                if (partner == null && !HerdYoung.goesToHerdOfAdult(other)) {
                    partner = other;
                }
            } else if (tried.add(group) && !group.reserve().isGathering(now)
                    && manager.tryJoin(group, entity.getUUID(), roster)) {
                return;
            }
        }
        if (partner == null) {
            return;
        }
        double socialFactor = groupSizeFactor(entity);
        // A capacity of 1 (a low social gene) starts no group: two would be over it.
        if (GroupManager.capacity(entity.getSpeciesData().group().groupSizeMax(), socialFactor) > 1) {
            manager.createLive(entity.getUUID(), partner.getUUID(), socialFactor, roster);
        }
    }

    /** Whether a member of the group is among the animals in the join reach. */
    private static boolean isNear(GroupManager manager, DinoGroup group, List<Dinosaur> nearby) {
        for (Dinosaur other : nearby) {
            if (manager.groupOf(other.getUUID()) == group) {
                return true;
            }
        }
        return false;
    }

    private static void mergeIntoStronger(GroupManager manager, DinoGroup.Roster roster, Dinosaur leader,
                                          DinoGroup own, List<Dinosaur> nearby) {
        float dominance = Dominance.of(leader);
        long now = leader.level().getGameTime();
        Set<DinoGroup> tried = new HashSet<>();
        for (Dinosaur other : nearby) {
            DinoGroup group = manager.groupOf(other.getUUID());
            if (group == null || group == own || !tried.add(group) || group.reserve().isGathering(now)) {
                continue;
            }
            UUID otherLeader = group.leader(roster);
            if (otherLeader != null
                    && Dominance.outranks(roster.dominance(otherLeader), otherLeader, dominance, leader.getUUID())
                    && manager.tryMerge(own, group, roster)) {
                return;
            }
        }
    }

    /** Whether the animal may be a member of a group. */
    static boolean canBeGrouped(Dinosaur dinosaur) {
        return dinosaur.isAlive() && !dinosaur.isYoung() && !dinosaur.isTame()
                && !dinosaur.isAlone()
                && dinosaur.getSpeciesData().carriedOver().canFormGroup();
    }

    /** The factor of the social gene, which sizes the herd or the pack that an animal starts, for as long as it lasts. */
    private static double groupSizeFactor(Dinosaur founder) {
        return founder.geneFactors().factor(GeneInit.SOCIAL.get());
    }
}
