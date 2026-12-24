package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.Objects;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket;
import net.dumbcode.projectnublar.network.s2c.EditAnswerPayload;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/**
 * The client's last view of the Sequencer of the open screen (F1.5b Task 16, D927): the server
 * sends it when the menu opens and when the Sequencer's view version or genome changes. The Edit
 * tab sends the version of its view with each edit and each "Save preset", and the server refuses
 * one of an older version. A view counts only once the page has shown it ({@link #show}): the drive
 * slot that came before the view is then in the page's model, so the version that an edit or a save
 * sends is that of the data the player saw. The Edit page notes its menu when it lays out ({@link
 * #open}), so a view of another menu is not taken, and the screen drops the view when it closes
 * ({@link #leave}). It also numbers and sends the edit packets of the screen ({@link #send}), and
 * hands the server's answers of the open menu to its Edit page ({@link #answer}). Not thread-safe:
 * the client thread only.
 */
public final class EditView {
    /** The version of no view: the server refuses any edit with it. */
    public static final int NO_VERSION = -1;

    /** The id of no menu. */
    private static final int NO_MENU = -1;

    private static int openMenu = NO_MENU;
    private static @Nullable EditViewPayload current;

    /** The version of the view that the Edit page's model stands for ({@link #show}). */
    private static int shownVersion = NO_VERSION;

    private static @Nullable Consumer<EditAnswerPayload> answers;
    private static int requests;

    private EditView() {
        throw new AssertionError("No EditView instances");
    }

    /**
     * Notes the menu of the screen that lays out its Edit page: only views and answers of that menu
     * are taken from now on. A view of another menu goes; the same menu, after a resize, keeps its
     * view.
     *
     * @param containerId the id of the open screen's menu
     * @param pageAnswers the Edit page's handler of the server's answers ({@link #answer})
     */
    static void open(int containerId, Consumer<EditAnswerPayload> pageAnswers) {
        answers = Objects.requireNonNull(pageAnswers, "pageAnswers");
        if (containerId != openMenu) {
            openMenu = containerId;
            current = null;
            shownVersion = NO_VERSION;
        }
    }

    /**
     * Takes a view from the server when it is of the open menu; a view of another menu changes
     * nothing. The client set-up hands this method to the payload's listener.
     *
     * @param payload the server's view
     * @throws NullPointerException if {@code payload} is null
     */
    public static void accept(EditViewPayload payload) {
        Objects.requireNonNull(payload, "payload");
        if (payload.containerId() == openMenu) {
            current = payload;
        }
    }

    /**
     * Hands the server's answer to an edit packet or a save to the Edit page of the open menu; an
     * answer of another menu, or with no screen open, changes nothing. The client set-up hands this
     * method to the payload's listener.
     *
     * @param payload the server's answer
     * @throws NullPointerException if {@code payload} is null
     */
    public static void answer(EditAnswerPayload payload) {
        Objects.requireNonNull(payload, "payload");
        Consumer<EditAnswerPayload> page = answers;
        if (page != null && payload.containerId() == openMenu) {
            page.accept(payload);
        }
    }

    /** Returns the last view of the open menu, or null before the server sent one. */
    public static @Nullable EditViewPayload current() {
        return current;
    }

    /**
     * Notes that the Edit page's model now stands for the last view. The page calls it at the end
     * of each refresh: the server sends the changed slots before a view, so the page has then taken
     * the drive of that view.
     */
    static void show() {
        EditViewPayload view = current;
        shownVersion = view == null ? NO_VERSION : view.viewVersion();
    }

    /**
     * Returns the version of the view that the Edit page has shown ({@link #show}), or {@link
     * #NO_VERSION} before it showed one. A view that came after the page's last refresh does not
     * count yet: an edit or a save made before the page took its drive is refused as stale.
     */
    static int version() {
        return shownVersion;
    }

    /**
     * Notes that the screen is not in front any more. With its menu still open, another screen lies
     * over it, such as a dialog of the server, and it comes back later: the view stays, and newer
     * ones are still taken, because the server sends each only once. Else it is {@link #clear}.
     *
     * @param isMenuOpen whether the player's open menu is still that of the screen
     */
    static void leave(boolean isMenuOpen) {
        if (!isMenuOpen) {
            clear();
        }
    }

    /** Drops the view, the menu and the page's answers: a closed screen and a new one call it. */
    public static void clear() {
        openMenu = NO_MENU;
        current = null;
        shownVersion = NO_VERSION;
        answers = null;
    }

    /**
     * Sends an edit wish to the server ({@link UpdateEditInfoPacket}) with the next number of the
     * client's edit packets: each send gets its own, so the server's answer names the send that it
     * answers.
     *
     * @param wish the Edit tab's data
     * @param pos the Sequencer's master cell
     * @param viewVersion the version of the view that the edit began on
     * @return the number of the send
     */
    static int send(DinoData wish, BlockPos pos, int viewVersion) {
        int request = ++requests;
        Services.NETWORK.sendToServer(new UpdateEditInfoPacket(wish, pos, viewVersion, request));
        return request;
    }
}
