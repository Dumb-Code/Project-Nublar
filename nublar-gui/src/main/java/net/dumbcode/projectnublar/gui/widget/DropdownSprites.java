package net.dumbcode.projectnublar.gui.widget;

import java.util.Objects;
import net.dumbcode.projectnublar.gui.NublarGuiConstants;
import net.minecraft.resources.Identifier;

/**
 * The open and close arrows that a {@link FilteredSelectionWidget} draws at the right end of its
 * filter line: {@code up} while the list is open, {@code down} while it is closed.
 *
 * <p>The {@link #NUBLAR} arrows are whole 11 x 7 sprites. The {@link #VANILLA} arrows are 11 x 7
 * regions of vanilla's 32 x 32 {@code transferable_list} sprites, and the widget crops them.
 *
 * @param up the arrow of an open list
 * @param down the arrow of a closed list
 */
public record DropdownSprites(Identifier up, Identifier down) {
    /** The Nublar arrows of machine screens (D289): {@code projectnublar:widget/dropdown_*}. */
    public static final DropdownSprites NUBLAR = new DropdownSprites(
            Identifier.fromNamespaceAndPath(NublarGuiConstants.MODID, "widget/dropdown_up"),
            Identifier.fromNamespaceAndPath(NublarGuiConstants.MODID, "widget/dropdown_down"));

    /** Vanilla's {@code transferable_list} sprites; the widget draws an 11 x 7 crop of each. */
    public static final DropdownSprites VANILLA = new DropdownSprites(
            Identifier.withDefaultNamespace("transferable_list/move_up"),
            Identifier.withDefaultNamespace("transferable_list/move_down"));

    /**
     * Checks that no sprite is missing.
     *
     * @throws NullPointerException if an id is {@code null}
     */
    public DropdownSprites {
        Objects.requireNonNull(up, "up");
        Objects.requireNonNull(down, "down");
    }
}
