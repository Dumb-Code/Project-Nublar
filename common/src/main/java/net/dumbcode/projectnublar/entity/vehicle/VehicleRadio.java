package net.dumbcode.projectnublar.entity.vehicle;

import net.minecraft.core.Holder;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;
import org.jetbrains.annotations.Nullable;

/**
 * The car radio: which disc is in it and whether it plays. It takes every item that vanilla's
 * jukebox takes, also one of another mod. The server counts how long the song runs, and each client
 * plays it ({@code CarRadio}). Server side, but for the two questions.
 */
public final class VehicleRadio {
    private VehicleRadio() {
        throw new AssertionError("No instances");
    }

    /** Returns whether the radio takes an item. */
    static boolean takes(ItemStack stack) {
        return JukeboxSong.fromStack(stack).isPresent();
    }

    /** Returns the song of the disc in the radio, or null when there is none. Both sides know. */
    public static @Nullable JukeboxSong song(VehicleEntity vehicle) {
        return JukeboxSong.fromStack(vehicle.disc()).map(Holder::value).orElse(null);
    }

    /**
     * Puts a disc into the radio and starts its song. The disc that was in it goes back to the
     * player, also when it is the same one.
     *
     * @param vehicle the vehicle
     * @param player the player who holds the disc
     * @param held the disc; one is taken, but not from a player in creative mode
     */
    static void insert(VehicleEntity vehicle, Player player, ItemStack held) {
        ItemStack before = vehicle.disc().copy();
        vehicle.setDisc(held.consumeAndReturn(1, player));
        vehicle.startRadio();
        vehicle.extras.song = song(vehicle);
        vehicle.extras.songTicks = 0;
        player.awardStat(Stats.PLAY_RECORD);
        player.getInventory().placeItemBackInInventory(before);
    }

    /** Stops the radio and gives the disc into the empty hand of a player. */
    static void takeOut(VehicleEntity vehicle, Player player, InteractionHand hand) {
        ItemStack disc = vehicle.disc().copy();
        vehicle.setDisc(ItemStack.EMPTY);
        stop(vehicle);
        player.setItemInHand(hand, disc);
    }

    /** Ends the music; the disc stays in. */
    static void stop(VehicleEntity vehicle) {
        vehicle.setFlag(VehicleEntity.RADIO_ON, false);
        vehicle.extras.song = null;
    }

    /** Counts the ticks of a song that runs and switches the radio off at its end. */
    static void tick(VehicleEntity vehicle) {
        VehicleExtras.State state = vehicle.extras;
        if (state.song == null) {
            return;
        }
        state.songTicks++;
        if (!vehicle.flag(VehicleEntity.RADIO_ON) || state.song.hasFinished(state.songTicks)) {
            stop(vehicle);
        }
    }
}
