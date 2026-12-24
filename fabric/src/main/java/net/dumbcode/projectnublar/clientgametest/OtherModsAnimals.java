package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Adds vanilla animals and dinosaurs to the stage of the other mods. GameTest thread only. */
final class OtherModsAnimals {
    private OtherModsAnimals() {
        throw new AssertionError("No instances");
    }

    /** Adds one animal that stands still and looks to the east. */
    @SuppressWarnings("unchecked")
    static UUID spawnStill(OtherModsRig rig, EntityType<?> type, Vec3 feet) {
        if (EntityInit.dinosaurTypes().contains(type)) {
            // Each type in that list is one of a dinosaur.
            return rig.animals.spawnWithNoWill(
                    (EntityType<? extends Dinosaur>) type, 1.0, feet, AnimalScene.EAST);
        }
        UUID id =
                rig.onServer(level -> {
                    Mob mob = add(level, type, feet);
                    mob.setNoAi(true);
                    return mob.getUUID();
                });
        rig.context.waitFor(client -> client.level.getEntity(id) != null);
        return id;
    }

    /** Adds a square of grown animals with their own will, this many blocks apart. */
    @SuppressWarnings("unchecked")
    static List<UUID> spawnHerd(
            OtherModsRig rig, EntityType<?> type, int count, Vec3 corner, double spacing) {
        int side = (int) Math.ceil(Math.sqrt(count));
        List<UUID> herd = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Vec3 feet = corner.add(i % side * spacing, 0, i / side * spacing);
            if (EntityInit.dinosaurTypes().contains(type)) {
                herd.add(
                        rig.animals.spawn(
                                (EntityType<? extends Dinosaur>) type,
                                1.0,
                                feet,
                                AnimalScene.EAST));
            } else {
                herd.add(rig.onServer(level -> add(level, type, feet).getUUID()));
            }
        }
        return List.copyOf(herd);
    }

    private static Mob add(ServerLevel level, EntityType<?> type, Vec3 feet) {
        Entity entity = type.create(level, EntitySpawnReason.EVENT);
        require(entity instanceof Mob, "No mob of " + type);
        Mob mob = (Mob) entity;
        mob.snapTo(feet.x, feet.y, feet.z, AnimalScene.EAST, 0F);
        mob.setYBodyRot(AnimalScene.EAST);
        mob.setYHeadRot(AnimalScene.EAST);
        mob.setPersistenceRequired();
        require(level.addFreshEntity(mob), mob + " was not added");
        return mob;
    }
}
