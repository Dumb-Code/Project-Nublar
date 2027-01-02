package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * The last time that an animal changed its mind: its brain left one rung of the activity ladder for
 * another. The Debug Stick puts it into words. Immutable, for the server's game thread.
 *
 * <p>The cause is the one decision that changed the pick. The ladder takes the highest rung that is
 * due. So an animal goes up because the gate of the new rung opened, and down because the gate of
 * the old one went away, also when the new rung was due all the time.
 *
 * @param from the rung that it left
 * @param to the rung that it is in since then
 * @param gameTime the game time of the change
 * @param hasOpened whether the new rung is the higher one
 * @param subject what the gate of the new rung opened for, if its writer said so; else null
 */
public record RungChange(
        DinoActivity from,
        DinoActivity to,
        long gameTime,
        boolean hasOpened,
        @Nullable Subject subject) {

    /** Returns the rung whose gate is the cause: it opened, or it went away. */
    public DinoActivity gate() {
        return this.hasOpened ? this.to : this.from;
    }

    /** Something that a gate opened for. It keeps no entity, so none outlives its death here. */
    public sealed interface Subject {
        /** The text of an entity; its arguments are the name of its type and its id. */
        String ENTITY_KEY = "debug.projectnublar.subject.entity";

        /** The text of a block; its arguments are the name of the block and its place. */
        String BLOCK_KEY = "debug.projectnublar.subject.block";

        /** Returns an entity as a subject. */
        static Subject of(Entity entity) {
            return new OfEntity(entity.getType(), entity.getId());
        }

        /** Returns the block that stands at a place now as a subject. */
        static Subject of(BlockGetter level, BlockPos pos) {
            return new OfBlock(level.getBlockState(pos).getBlock(), pos.immutable());
        }

        /** Returns its name for a player to read. */
        Component text();
    }

    private record OfEntity(EntityType<?> type, int id) implements Subject {
        @Override
        public Component text() {
            return Component.translatable(ENTITY_KEY, this.type.getDescription(), this.id);
        }
    }

    private record OfBlock(Block block, BlockPos pos) implements Subject {
        @Override
        public Component text() {
            return Component.translatable(
                    BLOCK_KEY, this.block.getName(), this.pos.toShortString());
        }
    }
}
