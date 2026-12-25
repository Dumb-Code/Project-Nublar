package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.network.s2c.EditAnswerPayload;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The client's last view of the open Sequencer screen (F1.5b Task 16, D927): only a view or an
 * answer of the open menu is taken, closing the screen drops the view, and with no view the version
 * is -1, which the server refuses.
 */
class EditViewTest {
    private static final int MENU = 3;
    private static final int OTHER_MENU = 4;

    /** The answers that reached the open screen's Edit page. */
    private final List<EditAnswerPayload> answered = new ArrayList<>();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void closeTheScreen() {
        EditView.clear();
    }

    @Test
    void aViewOfAnotherMenuIsNotTaken() {
        EditView.open(MENU, this.answered::add);
        EditViewPayload own = new EditViewPayload(MENU, 5);

        EditView.accept(new EditViewPayload(OTHER_MENU, 9));
        assertNull(EditView.current(), "a view of another menu was taken");
        EditView.accept(own);
        EditView.accept(new EditViewPayload(OTHER_MENU, 9));

        assertEquals(own, EditView.current());
        EditView.show();
        assertEquals(5, EditView.version());
        // The page lays out again after a resize: the view of its menu stays.
        EditView.open(MENU, this.answered::add);
        assertEquals(own, EditView.current());
        // Another menu's screen drops it.
        EditView.open(OTHER_MENU, this.answered::add);
        assertNull(EditView.current());
    }

    @Test
    void closingTheScreenClearsTheView() {
        EditView.open(MENU, this.answered::add);
        EditView.accept(new EditViewPayload(MENU, 5));
        EditView.show();

        EditView.clear();

        assertNull(EditView.current());
        assertEquals(EditView.NO_VERSION, EditView.version());
        EditView.accept(new EditViewPayload(MENU, 6));
        assertNull(EditView.current(), "a late view of the closed screen was taken");
    }

    /** A dialog lies over the screen and goes again: the server sends no second view for it. */
    @Test
    void aScreenThatComesBackToItsOpenMenuHasTheLastView() {
        EditView.open(MENU, this.answered::add);
        EditView.accept(new EditViewPayload(MENU, 5));
        EditView.show();

        EditView.leave(true);
        EditView.accept(new EditViewPayload(MENU, 6));
        EditView.open(MENU, this.answered::add);
        EditView.show();

        assertEquals(6, EditView.version());
        EditView.leave(false);
        assertEquals(EditView.NO_VERSION, EditView.version());
    }

    /**
     * A view counts only once the page has shown it: the drive slot that came before the view is
     * then in the page's model, so an edit or a save made before that sends the older version.
     */
    @Test
    void aViewCountsOnceThePageHasShownIt() {
        EditView.open(MENU, this.answered::add);
        EditView.accept(new EditViewPayload(MENU, 5));
        EditView.show();

        EditView.accept(new EditViewPayload(MENU, 6));
        assertEquals(5, EditView.version(), "a view that the page did not show yet counted");
        EditView.show();
        assertEquals(6, EditView.version());
    }

    @Test
    void anAnswerReachesOnlyThePageOfItsMenu() {
        EditAnswerPayload own = answer(MENU);
        EditView.answer(own);
        EditView.open(MENU, this.answered::add);

        EditView.answer(answer(OTHER_MENU));
        EditView.answer(own);
        EditView.clear();
        EditView.answer(own);

        assertEquals(List.of(own), this.answered);
    }

    @Test
    void withNoViewTheVersionIsMinusOne() {
        EditView.open(MENU, this.answered::add);

        assertNull(EditView.current());
        assertEquals(-1, EditView.version());
        assertEquals(-1, EditView.NO_VERSION);
    }

    private static EditAnswerPayload answer(int menu) {
        return new EditAnswerPayload(menu, EditAnswerPayload.Request.EDIT, 1, EditVerdict.OK, "");
    }
}
