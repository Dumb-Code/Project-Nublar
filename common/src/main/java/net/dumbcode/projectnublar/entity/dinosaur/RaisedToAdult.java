package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The advancement "Raised to adult" of each species (F2.1): the player who placed the egg gets it
 * when the animal that hatched from it is adult.
 *
 * <p>The hatch writes the id of that player into the animal's save ({@link NublarSaveContainer}).
 * It is a note for the advancement only, and gives no right to the animal. It goes when the player
 * gets the advancement, so an animal with no note has nothing left to give. While the player is
 * away, the note waits on the animal. An animal with no placer never has one: a bred, summoned or
 * spawned one, and one from an egg that a machine placed.
 *
 * <p>Cost: an animal that is not adult has one compare more per growth pass, and an adult one look
 * into its save container. An adult that waits for its player also has one look into the player
 * list. Nothing goes to a client before the advancement does.
 *
 * <p>Game-thread only.
 */
public final class RaisedToAdult {
    /** The one criterion of each of these advancements. Only this class and a command give it. */
    public static final String CRITERION = "raised";

    /** The saved key of the player who placed the egg. */
    private static final String RAISED_BY_KEY = "raised_by";

    private RaisedToAdult() {
        throw new AssertionError("No RaisedToAdult instances");
    }

    /**
     * Returns the id of the advancement of a species: {@code
     * projectnublar:species/velociraptor/raised_to_adult} for the Velociraptor. A species of a data
     * pack or of another mod has its own namespace, and may have no such advancement.
     *
     * @param species the entity type of the species
     * @return the advancement id
     */
    public static Identifier advancementId(EntityType<?> species) {
        return EntityType.getKey(species).withPath(path -> "species/" + path + "/raised_to_adult");
    }

    /**
     * Server: notes on a hatchling who placed its egg. Call it before the animal is in the world.
     *
     * @param baby the hatchling
     * @param placer the id of the player who placed the egg; null for none, which leaves no note
     */
    static void onHatch(Dinosaur baby, @Nullable UUID placer) {
        baby.saveContainer().put(RAISED_BY_KEY, UUIDUtil.CODEC, placer);
    }

    /**
     * Server: gives the advancement of an adult animal to the player who placed its egg, in
     * whatever dimension the player is, and removes the note. Does nothing for an animal that is
     * not adult, is dead or has no note, and nothing while the player is not on the server. A
     * species with no such advancement gives none, and its note goes too.
     *
     * @param animal the animal, at the end of its growth pass
     */
    static void tick(Dinosaur animal) {
        if (!animal.isAdult()) {
            return;
        }
        UUID placer = animal.saveContainer().get(RAISED_BY_KEY, UUIDUtil.CODEC).orElse(null);
        // A command can make a dead animal older, and a dead one gives nothing.
        if (placer == null
                || animal.isDeadOrDying()
                || !(animal.level() instanceof ServerLevel level)) {
            return;
        }
        MinecraftServer server = level.getServer();
        ServerPlayer player = server.getPlayerList().getPlayer(placer);
        if (player == null) {
            return;
        }

        AdvancementHolder advancement =
                server.getAdvancements().get(advancementId(animal.getType()));
        if (advancement != null) {
            PlayerAdvancements advancements = player.getAdvancements();
            // An animal beside a player who logs in ticks before him, and the client shows no toast
            // for the first packet after a login. So that packet goes out before the award.
            advancements.flushDirty(player, true);
            advancements.award(advancement, CRITERION);
        }
        animal.saveContainer().put(RAISED_BY_KEY, UUIDUtil.CODEC, null);
    }
}
