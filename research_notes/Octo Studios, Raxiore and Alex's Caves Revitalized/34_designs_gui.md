# Designs from the Relics client (GUI and HUD)

Source rows are in `06_relics_client.md`; verdicts are in `24_ledger_relics_client.md`. Titles use E-numbers, because D-numbers are plan decisions.

- All code is Nublar's own. The `java` blocks were compiled and tested in a scratch copy of the mod; nothing ran in the game. Vanilla calls were read in the unpacked 26.2 sources, Nublar calls in the repository.
- Every design is client only: nothing saved, nothing synced, no new packet, no new library, no clip, no shader, and no new look for an approved screen.
- "Start value, a guess" marks a number that nobody has measured. Tune it in game.
- Blocks marked `diff` show the place in the existing file. They are not full files.
- Paths: `C/` = `common/src/main/java/net/dumbcode/projectnublar/client/`, `W/` = `nublar-gui/src/main/java/net/dumbcode/projectnublar/gui/widget/`.

| Design | In game | Package |
| --- | --- | --- |
| E1 | Status panels in a lab row never cover each other | F1.10 follow-up |
| E2 | Every linked machine's tab can be reached | F1.10 follow-up |
| E3 | The hover box marks what just changed | F2.17 |
| E4 | The order wheel takes a flick, the wheel or the mouse | R04 |
| E5 | The logo grid of a paddock sign works by keyboard at 150 logos | F3.4 |
| E6 | Subtitles do not cover the speed and the key list | F4.3 follow-up, used again by F4.7 |
| E7 | A bite shows at the window's edge while a machine screen is open | F1.10 follow-up |

---

## E1. Status panels in a lab row never cover each other

**What the player sees.** In a row of machines, the panel of the machine looked at always shows whole, then the nearest ones. A panel that would lie over a shown one shrinks to its power dot. When the player walks or turns, the dots open to panels again, without flicker.

**Why it beats the plan.** The panel text keeps its size on screen from 2 to 10 blocks. At 854 × 480 a panel about 108 font pixels wide is about 130 pixels wide. Two machines 3 blocks apart are only about 103 pixels apart when seen from 10 blocks (calculated for FOV 70, not seen in game). The plan has no rule for that. The Incubator is the worst case: it has a row for each of its nine egg places, also for the empty ones.

**Package.** F1.10 follow-up. The F4.7 animal bar can use the same class. **Rows.** LB-49, LB-50, LB-28, LB-33.

**State.** Client only: up to 64 rectangles and two sets of covered positions, all reused.

**Steps.**
1. Twenty times a second each visible panel hands in its rectangle on the screen, its distance and whether the player looks at the machine.
2. At the start of the next twentieth, the panels are sorted: the one looked at, then by distance. A shown panel counts as 10 % nearer, so two machines at the same distance do not swap.
3. In that order, each panel that touches no panel already chosen shows. The others are covered.
4. A covered panel comes back only when a small gap is free too.
5. A covered panel draws one quad, its power dot.

**Formula.** `rank = distance × 0.9` for a shown panel, `distance` for a covered one, `−1` for the one looked at. Lengths are in halves of the window height.

| Value | Start | Source |
| --- | --- | --- |
| Update rate | every 50 ms | one game tick; it runs on real time, so it also works in a frozen game |
| Bonus of a shown panel | 0.9 | start value, a guess |
| Gap before a panel returns | 0.02 (about 5 pixels at 480) | start value, a guess |
| Most panels | 64 | start value; more than that show as today |

**Config.** None new. `status_display.enabled` and `.range` stay.

**Cost.** For n panels in range at most n²/2 comparisons, 20 times a second: 20 machines are 190. No allocation after the first frames. Dinosaurs add nothing, so 100 animals change nothing. A covered panel saves its frame, bars and text.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/machine/PanelClaims.java
package net.dumbcode.projectnublar.client.machine;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

/**
 * Decides which floating panels show when several would cover each other. The panel of the machine
 * that the player looks at always shows; the others take their room nearest first. The answer of
 * one step comes from the panels that were added in the step before.
 *
 * <p>All lengths are on the screen, in halves of the window height; y grows upwards. Client render
 * thread only.
 */
final class PanelClaims {
    /** The most panels of one step. A panel past it is never covered. */
    static final int MAX_PANELS = 64;

    /** The free gap that a covered panel needs around it before it shows again. Start value. */
    static final double RETURN_GAP = 0.02;

    /** The share of its distance that counts for a shown panel, so two do not swap. Start value. */
    static final double SHOWN_SHARE = 0.9;

    private static final double LOOKED_AT_RANK = -1;

    private final long[] keys = new long[MAX_PANELS];
    private final double[] lefts = new double[MAX_PANELS];
    private final double[] rights = new double[MAX_PANELS];
    private final double[] bottoms = new double[MAX_PANELS];
    private final double[] tops = new double[MAX_PANELS];
    private final double[] ranks = new double[MAX_PANELS];

    /** The indices of the panels, first in rank order, then those that show. */
    private final int[] order = new int[MAX_PANELS];

    private LongOpenHashSet covered = new LongOpenHashSet();
    private LongOpenHashSet nextCovered = new LongOpenHashSet();
    private int count;
    private long step = Long.MIN_VALUE;

    /**
     * Starts a step, unless it runs already: works out which panels of the last step are covered
     * and forgets them.
     *
     * @param step the number of the step, for example the time in twentieths of a second
     */
    void beginStep(long step) {
        if (step == this.step) {
            return;
        }
        resolve();
        this.step = step;
        this.count = 0;
    }

    /**
     * Adds a panel to this step. Add each panel once per step.
     *
     * @param key the panel's own number, for example the packed position of its machine
     * @param centreX the middle of its lower edge
     * @param bottom its lower edge
     * @param halfWidth half its width
     * @param height its height
     * @param distanceBlocks the distance from the camera, 0 or more
     * @param lookedAt whether the player looks at its machine
     */
    void add(
            long key,
            double centreX,
            double bottom,
            double halfWidth,
            double height,
            double distanceBlocks,
            boolean lookedAt) {
        if (this.count == MAX_PANELS) {
            return;
        }
        int panel = this.count++;
        this.keys[panel] = key;
        this.lefts[panel] = centreX - halfWidth;
        this.rights[panel] = centreX + halfWidth;
        this.bottoms[panel] = bottom;
        this.tops[panel] = bottom + height;
        double share = this.covered.contains(key) ? 1 : SHOWN_SHARE;
        this.ranks[panel] = lookedAt ? LOOKED_AT_RANK : distanceBlocks * share;
    }

    /**
     * Returns whether another panel lies over this one, so that it does not show whole.
     *
     * @param key the panel's number
     */
    boolean isCovered(long key) {
        return this.covered.contains(key);
    }

    private void resolve() {
        sort();
        this.nextCovered.clear();
        int shown = 0;
        for (int i = 0; i < this.count; i++) {
            int panel = this.order[i];
            long key = this.keys[panel];
            double gap = this.covered.contains(key) ? RETURN_GAP : 0;
            if (this.ranks[panel] != LOOKED_AT_RANK && touchesShown(panel, shown, gap)) {
                this.nextCovered.add(key);
            } else {
                // The places before i are read already, so the shown ones can stand there.
                this.order[shown++] = panel;
            }
        }
        LongOpenHashSet old = this.covered;
        this.covered = this.nextCovered;
        this.nextCovered = old;
    }

    /** Sorts by rank. The order hardly changes from step to step, and the list is short. */
    private void sort() {
        for (int i = 0; i < this.count; i++) {
            int place = i;
            while (place > 0 && this.ranks[this.order[place - 1]] > this.ranks[i]) {
                this.order[place] = this.order[place - 1];
                place--;
            }
            this.order[place] = i;
        }
    }

    private boolean touchesShown(int panel, int shown, double gap) {
        for (int i = 0; i < shown; i++) {
            int other = this.order[i];
            if (this.lefts[panel] - gap < this.rights[other]
                    && this.rights[panel] + gap > this.lefts[other]
                    && this.bottoms[panel] - gap < this.tops[other]
                    && this.tops[panel] + gap > this.bottoms[other]) {
                return true;
            }
        }
        return false;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/machine/PanelClaimsTest.java
package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which status panels show when several would cover each other. */
class PanelClaimsTest {
    private static final long NEAR = 1;
    private static final long FAR = 2;
    private static final long ASIDE = 3;

    private final PanelClaims claims = new PanelClaims();
    private long step;

    @Test
    void theNearerPanelShowsAndTheOneBehindItDoesNot() {
        add(FAR, 0.1, 8, false);
        add(NEAR, 0, 4, false);
        add(ASIDE, 1, 9, false);
        nextStep();

        assertFalse(claims.isCovered(NEAR));
        assertTrue(claims.isCovered(FAR));
        assertFalse(claims.isCovered(ASIDE), "it touches no other panel");
    }

    @Test
    void theMachineThatThePlayerLooksAtAlwaysShows() {
        add(NEAR, 0, 4, false);
        add(FAR, 0.1, 8, true);
        nextStep();

        assertFalse(claims.isCovered(FAR));
        assertTrue(claims.isCovered(NEAR));
    }

    @Test
    void twoPanelsAtAboutTheSameDistanceDoNotSwap() {
        add(NEAR, 0, 4.9, false);
        add(FAR, 0.1, 5, false);
        nextStep();
        add(NEAR, 0, 5, false);
        add(FAR, 0.1, 4.9, false);
        nextStep();
        assertTrue(claims.isCovered(FAR), "a hair nearer is not enough");

        add(NEAR, 0, 6, false);
        add(FAR, 0.1, 4.9, false);
        nextStep();
        assertFalse(claims.isCovered(FAR));
        assertTrue(claims.isCovered(NEAR));
    }

    @Test
    void aCoveredPanelComesBackOnlyWithAGap() {
        add(NEAR, 0, 4, false);
        add(FAR, 0.1, 8, false);
        nextStep();

        // Each panel is 0.4 wide, so at 0.41 the gap is 0.01.
        add(NEAR, 0, 4, false);
        add(FAR, 0.41, 8, false);
        nextStep();
        assertTrue(claims.isCovered(FAR));

        add(NEAR, 0, 4, false);
        add(FAR, 0.43, 8, false);
        nextStep();
        assertFalse(claims.isCovered(FAR));
    }

    @Test
    void aSecondCallInTheSameStepChangesNothing() {
        nextStep();
        add(NEAR, 0, 4, false);
        claims.beginStep(step);
        add(FAR, 0.1, 8, false);
        nextStep();

        assertTrue(claims.isCovered(FAR));
    }

    @Test
    void aPanelPastTheLimitShows() {
        for (int i = 0; i < PanelClaims.MAX_PANELS; i++) {
            add(100 + i, 0, 1 + i, false);
        }
        add(FAR, 0, 90, false);
        nextStep();

        assertFalse(claims.isCovered(FAR));
        assertTrue(claims.isCovered(101));
    }

    private void add(long key, double centreX, double distanceBlocks, boolean lookedAt) {
        claims.add(key, centreX, 0, 0.2, 0.2, distanceBlocks, lookedAt);
    }

    private void nextStep() {
        step++;
        claims.beginStep(step);
    }
}
```

**Called from** `C/machine/StatusDisplay.java` (new method, and `submit`, line 373) and `C/machine/MachineRenderer.java:918` (extract). `HoverBoxOverlay` keeps the master that its tick found (`lookedAt`) and gives it out as `isLookedAt(BlockPos)`.

```diff
 // StatusDisplay
+    /** The room of the panels of all machines. */
+    private static final PanelClaims CLAIMS = new PanelClaims();
+    private static final int STEP_MILLIS = 50;
+    private long claimedStep = Long.MIN_VALUE;
+
+    /** Hands in the panel's place on the screen, once per step. */
+    void claim(BlockPos master, CameraRenderState camera, double distanceBlocks, boolean lookedAt) {
+        long step = Util.getMillis() / STEP_MILLIS;
+        CLAIMS.beginStep(step);
+        float scale = scale(master, camera, distanceBlocks);
+        if (step == this.claimedStep || scale <= 0) {
+            return;
+        }
+        this.claimedStep = step;
+        double x = master.getX() - camera.pos.x + this.anchorX;
+        double y = master.getY() - camera.pos.y + this.anchorY;
+        double z = master.getZ() - camera.pos.z + this.anchorZ;
+        var view = camera.viewRotationMatrix;
+        double depth = -(view.m02() * x + view.m12() * y + view.m22() * z);
+        double zoom = Math.abs(camera.projectionMatrix.m11()) / depth;
+        double across = view.m00() * x + view.m10() * y + view.m20() * z;
+        double up = view.m01() * x + view.m11() * y + view.m21() * z;
+        CLAIMS.add(master.asLong(), across * zoom, up * zoom, this.width / 2.0 * scale * zoom,
+                this.height * scale * zoom, distanceBlocks, lookedAt);
+    }

 // StatusDisplay.submit, after poseStack.scale(scale, -scale, scale)
+        if (CLAIMS.isCovered(master.asLong())) {
+            int icon = MachineSprites.POWER_ICON_SIZE;
+            poseStack.translate(-INSET_PIXELS - icon / 2.0F, -INSET_PIXELS - icon, 0.0F);
+            collector.submitCustomGeometry(poseStack, this.powered ? this.poweredType
+                    : this.unpoweredType, this.dotDrawer);
+            poseStack.popPose();
+            return;
+        }
         poseStack.translate(-this.width / 2.0F, -this.height, 0.0F);

 // MachineRenderer.extractRenderState, inside if (showsStatus(machine, distanceSqr))
+            status.claim(machine.getBlockPos(), Minecraft.getInstance().gameRenderer
+                    .gameRenderState().levelRenderState.cameraRenderState,
+                    Math.sqrt(distanceSqr), HoverBoxOverlay.isLookedAt(machine.getBlockPos()));
```

**Second step, the Incubator.** `StatusDisplay.update` (line 277) builds a line for every task. Give `MachineBlockEntity` a method `showsTaskLine(int task)` that returns true. The Incubator returns `eggKind(place) != EggKind.NONE`; the client has that value from `writeSync` (`IncubatorBlockEntity.java:985`). The panel then has one row per egg, as the plan says (backlog line 3281), and none for an empty place.

**More tests.** Client GameTest: five machines 3 blocks apart, seen from 11 blocks along the row: no two whole panels touch. Turn the look to the last one: its panel shows whole within two ticks. Incubator with two eggs: two rows.

---

## E2. Every linked machine's tab can be reached

**What the player sees.** When a lab has more machines than fit above the screen, the tab row slides: the mouse wheel over the tabs moves it one tab per notch. A strip of the next tab shows at the edge, so the player sees that there is more. The open machine's tab is always in view. Ctrl + Tab opens the next machine in reach, Ctrl + Shift + Tab the one before.

**Why it beats the plan.** F1.10 allows 32 tabs, but the row has no end (fault 2). In a window 427 GUI pixels wide about 10 tabs fit, at 320 about 8. The others are outside the window. The row also takes the keyboard focus and does nothing with it. Ctrl + Tab is what vanilla's own tab bar uses (`TabNavigationBar.keyPressed`).

**Package.** F1.10 follow-up. **Rows.** LB-68, LB-69, LB-153, LB-167, LB-183, LB-341, LB-352, LB-361.

**State.** Client only, in the widget: the row's place. A rebuilt row takes over the old place.

**Steps.** 1. The room is the window width minus the frame's left edge minus 2. 2. If all tabs fit, nothing changes. 3. A new row shows the open tab at once. 4. A notch moves the target by one tab, the row glides after it. 5. Clicks and tooltips count from the moved row.

**Formula.** `offset = clamp(target, 0, rowWidth − room)`; tab i stands at `left + 29 i − offset`.

| Value | Start | Source |
| --- | --- | --- |
| Strip of the next tab | 8 pixels | start value, a guess |
| Glide | spring 260, critical | the approved list scroll, `ListScroll.EASE` |

**Config.** None. Reduced motion makes the row jump, through `ExactSpring`.

**Cost.** One spring step per frame while a machine screen is open. Tabs outside the scissor can be skipped. Nothing for animals.

```java
// file: nublar-gui/src/main/java/net/dumbcode/projectnublar/gui/widget/TabWindow.java
package net.dumbcode.projectnublar.gui.widget;

import java.util.function.IntPredicate;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;

/**
 * The part of a tab row that shows when the row is wider than its room. The row glides to its new
 * place on a spring that never passes it; with reduced motion it moves at once.
 *
 * <p>Every x is in GUI pixels from the left edge of the room. Client thread only.
 */
public final class TabWindow {
    /** How much of the tab beside a revealed one stays in view, in GUI pixels. Start value. */
    public static final int PEEK = 8;

    /** The spring of the approved list scroll. */
    private static final ExactSpring.Tuning GLIDE = new ExactSpring.Tuning(260, 1);

    private final int count;
    private final int spacing;
    private final int tabWidth;
    private final int room;
    private final ExactSpring position = new ExactSpring(GLIDE, 0);
    private double target;

    /**
     * Makes the window at the start of its row.
     *
     * @param count the number of tabs, 1 or more
     * @param spacing the distance from one tab's left edge to the next one's
     * @param tabWidth the width of a tab
     * @param room the width that the row can take
     */
    public TabWindow(int count, int spacing, int tabWidth, int room) {
        this.count = count;
        this.spacing = spacing;
        this.tabWidth = tabWidth;
        this.room = Math.max(0, room);
    }

    private int rowWidth() {
        return (this.count - 1) * this.spacing + this.tabWidth;
    }

    /** Returns the width that shows: the whole row, or the room when the row is wider. */
    public int width() {
        return Math.min(rowWidth(), this.room);
    }

    /** Returns how far the row can move; 0 when every tab fits. */
    public int maxOffset() {
        return Math.max(0, rowWidth() - this.room);
    }

    /**
     * Moves the row by the mouse wheel, one tab for each step.
     *
     * @param steps the wheel steps, above 0 towards the first tab
     */
    public void wheel(int steps) {
        glideTo(this.target - (double) steps * this.spacing);
    }

    /**
     * Moves the row just far enough to show a whole tab and a strip of the tabs beside it.
     *
     * @param index the tab's index
     */
    public void reveal(int index) {
        int highest = index * this.spacing - PEEK;
        int lowest = index * this.spacing + this.tabWidth + PEEK - this.room;
        glideTo(Math.clamp(this.target, Math.min(lowest, highest), highest));
    }

    /**
     * Sets the place at once, for a row that takes over from an older one.
     *
     * @param offset the offset of the older row
     */
    public void jumpTo(double offset) {
        glideTo(offset);
        settle();
    }

    /** Ends the glide at once. */
    public void settle() {
        this.position.snap(this.target);
    }

    private void glideTo(double offset) {
        this.target = Math.clamp(offset, 0.0, (double) maxOffset());
        this.position.set(this.target);
    }

    /**
     * Moves the glide on by one frame.
     *
     * @param stepSeconds the length of the frame in seconds
     */
    public void step(double stepSeconds) {
        this.position.step(stepSeconds);
    }

    /** Returns how far the row stands to the left in this frame, in whole GUI pixels. */
    public int offset() {
        return (int) Math.round(this.position.value());
    }

    /**
     * Returns the tab at a place, or -1 for a gap and for a place outside the room.
     *
     * @param x the place
     */
    public int tabAt(double x) {
        if (x < 0 || x >= width()) {
            return -1;
        }
        double inRow = x + offset();
        int index = (int) (inRow / this.spacing);
        boolean onTab = index < this.count && inRow - index * this.spacing < this.tabWidth;
        return onTab ? index : -1;
    }

    /**
     * Returns the next tab that can be opened, past the end again from the start.
     *
     * @param from the open tab
     * @param direction 1 for the next tab, -1 for the one before
     * @param count the number of tabs
     * @param reachable whether the tab of an index can be opened
     * @return the index, or -1 when there is no other
     */
    public static int nextTab(int from, int direction, int count, IntPredicate reachable) {
        for (int i = 1; i < count; i++) {
            int index = Math.floorMod(from + direction * i, count);
            if (reachable.test(index)) {
                return index;
            }
        }
        return -1;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/machine/TabWindowTest.java
package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.gui.widget.TabWindow;
import org.junit.jupiter.api.Test;

/** The part of a long tab row that shows. A tab is 28 wide and the next starts 29 further on. */
class TabWindowTest {
    /** Twelve tabs are 347 wide, so this row can move by 107. */
    private final TabWindow longRow = new TabWindow(12, 29, 28, 240);

    @Test
    void aRowThatFitsDoesNotMove() {
        TabWindow row = new TabWindow(5, 29, 28, 240);
        row.wheel(-3);
        row.settle();

        assertEquals(144, row.width());
        assertEquals(0, row.offset());
        assertEquals(4, row.tabAt(143));
        assertEquals(-1, row.tabAt(144));
    }

    @Test
    void oneNotchMovesOneTabAndTheEndsHold() {
        longRow.wheel(-1);
        longRow.settle();
        assertEquals(29, longRow.offset());
        assertEquals(1, longRow.tabAt(0));
        assertEquals(-1, longRow.tabAt(28), "the gap between two tabs");

        longRow.wheel(-20);
        longRow.settle();
        assertEquals(107, longRow.offset());

        longRow.wheel(20);
        longRow.settle();
        assertEquals(0, longRow.offset());
    }

    @Test
    void theOpenTabComesIntoView() {
        longRow.reveal(11);
        longRow.settle();
        assertEquals(11, longRow.tabAt(239));
        assertEquals(-1, longRow.tabAt(240), "outside the room");

        longRow.reveal(0);
        longRow.settle();
        assertEquals(0, longRow.tabAt(0));
    }

    @Test
    void aTabInTheMiddleKeepsAStripOfTheNextOne() {
        longRow.reveal(8);
        longRow.settle();

        // The tab ends at 8 * 29 + 28 = 260, and 8 more pixels show.
        assertEquals(28, longRow.offset());
        assertEquals(9, longRow.tabAt(239));
    }

    @Test
    void aRebuiltRowKeepsItsPlaceInsideItsNewEnds() {
        longRow.jumpTo(500);
        assertEquals(107, longRow.offset());
    }

    @Test
    void theNextTabSkipsTheMachinesOutOfReach() {
        assertEquals(3, TabWindow.nextTab(1, 1, 4, index -> index != 2));
        assertEquals(0, TabWindow.nextTab(3, 1, 4, index -> index != 2));
        assertEquals(1, TabWindow.nextTab(3, -1, 4, index -> index != 2));
        assertEquals(-1, TabWindow.nextTab(1, 1, 4, index -> false));
    }
}
```

**Called from** `W/TabBarWidget.java` (constructor, `tabAt` line 119, `extractWidgetRenderState` line 132) and `C/machine/MachineScreen.java:156` (`showTabs`).

```diff
 // TabBarWidget: new constructor parameters roomRight (the window width - 2) and startOffset
+    private final TabWindow window;          // new TabWindow(tabs.size(), TAB_SPACING, TAB_WIDTH, roomRight - left)
+    private final ScrollWheelHandler wheel = new ScrollWheelHandler();
     // super(...): the width is window.width() instead of rowWidth(tabs)
     // constructor end: window.jumpTo(startOffset); if (openIndex >= 0) { window.reveal(openIndex); window.settle(); }
 
     private int tabAt(double mouseX, double mouseY) {
-        double fromLeft = mouseX - getX(); ...
+        int index = this.window.tabAt(mouseX - getX());
+        return index >= 0 && mouseY >= tabTop(index) && mouseY < getBottom() ? index : -1;
     }
 
     // extractWidgetRenderState: window.step(seconds since the last frame) first
-            int x = getX() + i * TAB_SPACING;
+            int x = getX() + i * TAB_SPACING - this.window.offset();
 
+    @Override
+    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
+        if (!isMouseOver(mouseX, mouseY) || this.window.maxOffset() == 0) {
+            return false;
+        }
+        Vector2i steps = this.wheel.onMouseScroll(scrollX, scrollY);
+        this.window.wheel(steps.y == 0 ? -steps.x : steps.y);
+        return true;
+    }
+
+    /** Opens the next machine in reach; false when there is none. */
+    public boolean openNext(int direction) {
+        int next = TabWindow.nextTab(this.openIndex, direction, this.tabs.size(),
+                index -> this.tabs.get(index).enabled());
+        if (next < 0) {
+            return false;
+        }
+        this.onSelect.accept(next);
+        return true;
+    }

 // MachineScreen: showTabs passes this.width - 2 and the old bar's window.offset() (0 without one)
+    @Override
+    public boolean keyPressed(KeyEvent event) {
+        if (this.tabBar != null && event.isCycleFocus() && event.hasControlDownWithQuirk()) {
+            return this.tabBar.openNext(event.hasShiftDown() ? -1 : 1);
+        }
+        return super.keyPressed(event);
+    }
```

**More tests.** Extend `TabBarWidgetTest`: 32 tabs in a window of 320: each tab can be clicked after some notches, and the tooltip names the moved tab. Client GameTest: Ctrl + Tab in the Processor opens the Sequencer; a machine out of reach is skipped.

---

## E3. The hover box marks what just changed

**What the player sees.** A player watches a Triceratops while it drinks. The thirst icon goes and the hunger icon comes, with one short swell of the new icon. The same happens to the mood face when the mood changes. Nothing swells when the box first shows.

**Why it beats the plan.** F2.17 swaps the icon in one frame. Two small icons of one style are easy to miss, and the change is the news: "the water helped". It is one swell, not a pulse, so the rule of one glow at a time holds.

**Package.** F2.17. **Rows.** LB-170, LB-173, LB-195, LB-271, LB-376.

**State.** Client only: per icon place the last value and the time of its change.

**Steps.** 1. Each client tick the box gives the pulse the id of the icon that shows. 2. The first value after `clear` starts nothing. 3. A new value starts the swell. 4. The frame draws the icon about its middle at `scale`.

**Formula.** `p = age / 0.3 s`; `scale = 1 + 0.12 × sin(π √p)`. The peak is at a quarter of the time: quick out, slow back.

| Value | Start | Source |
| --- | --- | --- |
| Length | 0.3 s | the pop-up time of D312 (`Easing.POPUP_OUTLINE_IN_SECONDS`) |
| Growth | 12 % (about 1 pixel on each side of a 16-pixel icon) | start value, a guess |

**Config.** None. Reduced motion: scale stays 1; the new icon itself is the message.

**Cost.** One comparison per tick and one sine per frame, for the one animal looked at. The same with 100 animals.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/machine/ChangePulse.java
package net.dumbcode.projectnublar.client.machine;

import net.dumbcode.projectnublar.gui.motion.MotionSettings;

/**
 * One short swell of a small picture when what it shows has changed. The first value that it shows
 * starts no swell, and with reduced motion ({@link MotionSettings#reducedMotion()}) none does.
 *
 * <p>Client thread only.
 */
public final class ChangePulse {
    /** The length of the swell, in seconds: the time of a pop-up. */
    public static final double LENGTH_SECONDS = 0.3;

    /** By how much the picture grows at most, as a share of its size. Start value. */
    public static final double GROWTH = 0.12;

    private boolean known;
    private int shown;
    private double changedAtSeconds = Double.NEGATIVE_INFINITY;

    /**
     * Takes the value that shows now.
     *
     * @param value the value, for example the id of an icon
     * @param nowSeconds the time in seconds
     */
    public void show(int value, double nowSeconds) {
        if (this.known && value != this.shown) {
            this.changedAtSeconds = nowSeconds;
        }
        this.known = true;
        this.shown = value;
    }

    /** Forgets the value: the picture is gone, or shows another animal. */
    public void clear() {
        this.known = false;
        this.changedAtSeconds = Double.NEGATIVE_INFINITY;
    }

    /**
     * Returns the size of the picture in this frame, as a factor: 1 at rest.
     *
     * @param nowSeconds the time in seconds, of the same clock as in {@link #show}
     */
    public double scale(double nowSeconds) {
        double share = (nowSeconds - this.changedAtSeconds) / LENGTH_SECONDS;
        if (MotionSettings.reducedMotion() || share < 0 || share >= 1) {
            return 1;
        }
        return 1 + GROWTH * Math.sin(Math.PI * Math.sqrt(share));
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/machine/ChangePulseTest.java
package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The swell of an icon that has changed. */
class ChangePulseTest {
    private static final double EXACT = 1.0e-9;
    private static final int THIRST = 1;
    private static final int HUNGER = 2;

    private final ChangePulse pulse = new ChangePulse();

    @AfterEach
    void motionAsBefore() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    @Test
    void theFirstValueStartsNothing() {
        pulse.show(THIRST, 10);
        assertEquals(1, pulse.scale(10.05), EXACT);
    }

    @Test
    void aNewValueSwellsOnceAndGoesBack() {
        pulse.show(THIRST, 10);
        pulse.show(HUNGER, 11);
        pulse.show(HUNGER, 11.05);

        assertEquals(1, pulse.scale(11), EXACT);
        assertEquals(1.12, pulse.scale(11.075), 1.0e-6, "the peak, a quarter of the way");
        assertEquals(1, pulse.scale(11.3), EXACT);
        assertEquals(1, pulse.scale(20), EXACT);
    }

    @Test
    void anotherAnimalStartsNothing() {
        pulse.show(THIRST, 10);
        pulse.clear();
        pulse.show(HUNGER, 11);
        assertEquals(1, pulse.scale(11.075), EXACT);
    }

    @Test
    void reducedMotionShowsTheNewValueWithNoSwell() {
        MotionSettings.setSource(new MotionSettings.Fixed(true, ContrastLevel.STANDARD));
        pulse.show(THIRST, 10);
        pulse.show(HUNGER, 11);
        assertEquals(1, pulse.scale(11.075), EXACT);
    }
}
```

**Called from** the dinosaur provider that F2.17 adds to `C/machine/HoverBoxOverlay.java`: `show` in `clientTick` (line 74), `clear` where the lines are cleared (line 83) and when the target changes, `scale` in `extract`:

```diff
+        float scale = (float) this.needPulse.scale(nowSeconds);
+        graphics.pose().pushMatrix();
+        graphics.pose().translate(x + ICON_SIZE / 2.0F, y + ICON_SIZE / 2.0F);
+        graphics.pose().scale(scale);
+        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, icon, -ICON_SIZE / 2, -ICON_SIZE / 2, ICON_SIZE, ICON_SIZE);
+        graphics.pose().popMatrix();
```

---

## E4. The order wheel takes a flick, the wheel or the mouse

**What the player sees.** The player walks beside a raptor, holds the use key, flicks the mouse to the lower right and lets go: "defend". Each order always lies in the same direction, so after a while the hand knows it. Letting go in the middle changes nothing. The mouse wheel or an arrow key steps round the ring instead.

**Why it beats the plan.** The plan (backlog 11445) opens six buttons after the hold; the player must then aim at a small button and click. A whole sixth of the circle is a far larger target than a button. The choice does not jump on the line between two slots.

**Package.** R04 (D782, audit 543). It adds one way to pick; click, Tab and Enter stay. **Rows.** LB-7, LB-8, LB-62, LB-63, LB-66, LB-69, LB-77.

**State.** Client only, per opening: the pointer from the middle, the slot. One PICK packet as planned.

**Steps.** 1. The held use key opens the wheel; the pointer stands in the middle. 2. Mouse moves shift the pointer; it cannot leave a circle, so the way back is short. 3. Inside the dead zone there is no slot. 4. Outside, the angle gives the slot. The present slot holds 8 degrees beyond its border. 5. Release: a slot sends one PICK, no slot closes with no packet. 6. A notch or an arrow key puts the pointer on the next slot.

**Formula.** `angle = atan2(x, −y)`, 0 at the top and clockwise; `slot = round(angle / (360 / 6)) mod 6`.

| Value | Start | Source |
| --- | --- | --- |
| Dead zone | 12 GUI pixels | start value, a guess |
| Reach of the pointer | 48 GUI pixels | start value, a guess |
| Hold beyond the border | 8 degrees of 60 | start value, a guess |

**Config.** None beyond `orders.wheel_hold_ticks`.

**Cost.** A few sums per mouse move while the wheel is open.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/order/OrderWheelAim.java
package net.dumbcode.projectnublar.client.order;

/**
 * Which slot of a ring the player points at. The pointer starts in the middle and moves with the
 * mouse, but never leaves a circle, so the way to another slot stays short. Slot 0 is at the top;
 * the others follow clockwise.
 *
 * <p>Lengths are GUI pixels; y grows downwards. Client thread only.
 */
public final class OrderWheelAim {
    /** No slot: the pointer is still near the middle. */
    public static final int NONE = -1;

    /** Nearer to the middle than this, the pointer picks nothing. Start value. */
    static final double DEAD_ZONE = 12;

    /** The pointer gets no farther from the middle than this. Start value. */
    static final double REACH = 48;

    /** How far past its border the present slot stays picked. Start value. */
    static final double STICKY_DEGREES = 8;

    private static final double FULL_TURN = 360;

    private final int slots;
    private final double slotDegrees;
    private double x;
    private double y;
    private int slot = NONE;

    /**
     * Makes the aim of a ring that has just opened.
     *
     * @param slots the number of slots, 2 or more
     * @throws IllegalArgumentException if there are fewer than two slots
     */
    public OrderWheelAim(int slots) {
        if (slots < 2) {
            throw new IllegalArgumentException("a ring needs two slots or more: " + slots);
        }
        this.slots = slots;
        this.slotDegrees = FULL_TURN / slots;
    }

    /**
     * Moves the pointer.
     *
     * @param dx the way to the right
     * @param dy the way down
     */
    public void move(double dx, double dy) {
        pointAt(this.x + dx, this.y + dy);
        this.slot = slotAtPointer();
    }

    /**
     * Goes round the ring, as with the mouse wheel or an arrow key. From the middle, the first step
     * goes to slot 0, or to the last slot for a step back.
     *
     * @param steps the number of slots, above 0 clockwise; 0 changes nothing
     */
    public void step(int steps) {
        if (steps == 0) {
            return;
        }
        if (this.slot == NONE) {
            this.slot = steps > 0 ? 0 : this.slots - 1;
        } else {
            this.slot = Math.floorMod(this.slot + steps, this.slots);
        }
        double angle = Math.toRadians(this.slot * this.slotDegrees);
        pointAt(REACH * Math.sin(angle), -REACH * Math.cos(angle));
    }

    /** Returns the slot that the player points at, or {@link #NONE}. */
    public int slot() {
        return this.slot;
    }

    private void pointAt(double newX, double newY) {
        double length = Math.hypot(newX, newY);
        double share = length > REACH ? REACH / length : 1;
        this.x = newX * share;
        this.y = newY * share;
    }

    private int slotAtPointer() {
        if (Math.hypot(this.x, this.y) < DEAD_ZONE) {
            return NONE;
        }
        double angle = Math.toDegrees(Math.atan2(this.x, -this.y));
        if (this.slot != NONE) {
            double past = Math.IEEEremainder(angle - this.slot * this.slotDegrees, FULL_TURN);
            if (Math.abs(past) <= this.slotDegrees / 2 + STICKY_DEGREES) {
                return this.slot;
            }
        }
        return Math.floorMod(Math.round(angle / this.slotDegrees), this.slots);
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/order/OrderWheelAimTest.java
package net.dumbcode.projectnublar.client.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Pointing at the slots of the order wheel. Six slots are 60 degrees each. */
class OrderWheelAimTest {
    private final OrderWheelAim aim = new OrderWheelAim(6);
    private double x;
    private double y;

    @Test
    void aSmallTwitchPicksNothing() {
        aim.move(5, -5);
        assertEquals(OrderWheelAim.NONE, aim.slot());
    }

    @Test
    void theSlotsGoClockwiseFromTheTop() {
        for (int slot = 0; slot < 6; slot++) {
            OrderWheelAim fresh = new OrderWheelAim(6);
            double angle = Math.toRadians(slot * 60);
            fresh.move(30 * Math.sin(angle), -30 * Math.cos(angle));
            assertEquals(slot, fresh.slot(), "slot " + slot);
        }
    }

    @Test
    void thePresentSlotHoldsALittlePastItsBorder() {
        pointTo(0);
        pointTo(35);
        assertEquals(0, aim.slot(), "5 degrees past the border");
        pointTo(40);
        assertEquals(1, aim.slot());
        pointTo(25);
        assertEquals(1, aim.slot(), "the new slot holds as well");
    }

    @Test
    void aLongPushNeedsNoLongWayBack() {
        aim.move(0, -1_000);
        assertEquals(0, aim.slot());
        aim.move(0, 68);
        assertEquals(3, aim.slot());
    }

    @Test
    void backInTheMiddleNothingIsPicked() {
        pointTo(120);
        assertEquals(2, aim.slot());
        aim.move(-x, -y);
        assertEquals(OrderWheelAim.NONE, aim.slot());
    }

    @Test
    void theWheelStepsRoundTheRing() {
        aim.step(1);
        assertEquals(0, aim.slot());
        aim.step(-1);
        assertEquals(5, aim.slot());
        aim.step(2);
        assertEquals(1, aim.slot());
        aim.step(0);
        assertEquals(1, aim.slot());
    }

    @Test
    void aStepBackFromTheMiddleStartsAtTheLastSlot() {
        aim.step(-1);
        assertEquals(5, aim.slot());
    }

    @Test
    void aRingNeedsTwoSlots() {
        assertThrows(IllegalArgumentException.class, () -> new OrderWheelAim(1));
    }

    /** Moves the pointer to a place 30 pixels from the middle. */
    private void pointTo(double degrees) {
        double newX = 30 * Math.sin(Math.toRadians(degrees));
        double newY = -30 * Math.cos(Math.toRadians(degrees));
        aim.move(newX - x, newY - y);
        x = newX;
        y = newY;
    }
}
```

**Called from** the wheel screen that R04 adds: `mouseMoved` gives the difference to the last mouse place, `mouseScrolled` gives `-steps.y` from a vanilla `ScrollWheelHandler`, the arrow keys give 1 or −1. The release of the use key reads `slot()` once and closes. Until the art is Done, the picked slot is the vanilla button that has the focus.

**More tests.** Client GameTest on top of audit 543: hold, move the mouse 30 pixels down, release: one PICK for slot 3. Hold and release with no move: no packet.

---

## E5. The logo grid of a paddock sign works by keyboard at 150 logos

**What the player sees.** The Down key goes from the search field into the logos, the arrows walk through the grid and the view follows. Up from the first line goes back to the field. In a short last line, Down lands on the last logo instead of doing nothing. 150 logos scroll as smoothly as a list of 30.

**Why it beats the plan.** Audits 451 and 452 ask for the first Down and for Enter. They say nothing about the way through the grid or back. Nublar has a good list (`ListScroll`), but no grid.

**Package.** F3.4. **Rows.** LB-300, LB-256, LB-299.

**State.** Client only: the focused index and one `ListScroll` whose rows are the lines of the grid.

**Steps.** 1. `fitting` works out the columns when the screen is laid out. 2. After each search: `scroll.setRowCount(grid.lineCount(found))`. 3. Draw only lines `firstVisibleRow` to `endOfVisibleRows`. 4. An arrow key gives the new index, then `scroll.reveal(grid.lineOf(index))`. 5. A click uses `rowAt(y)` and the column.

**Formula.** `line = index / columns`, `lines = ceil(count / columns)`.

**Values.** The size of a cell comes from the approved sign screen mock-up. **Config.** None.

**Cost.** Layers of the visible logos only: with 6 columns and 5 lines at most 36 in place of 150. Nothing for animals.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/sign/LogoGrid.java
package net.dumbcode.projectnublar.client.sign;

/**
 * The places of the logos in the grid of the sign screen: lines of equal length, filled from left
 * to right, the last one often shorter. An index counts the logos that the search has found.
 *
 * @param columns the logos in a line, 1 or more
 */
record LogoGrid(int columns) {
    /** The place above the first line: the search field. */
    static final int SEARCH_FIELD = -1;

    /** No logo at a place. */
    static final int NO_LOGO = -1;

    /**
     * Checks the number of columns.
     *
     * @throws IllegalArgumentException if there is no column
     */
    LogoGrid {
        if (columns < 1) {
            throw new IllegalArgumentException("a grid needs a column: " + columns);
        }
    }

    /**
     * Returns the grid with as many columns as fit, at least one.
     *
     * @param viewWidth the width of the view in GUI pixels
     * @param cellSize the width of a cell in GUI pixels, above 0
     */
    static LogoGrid fitting(int viewWidth, int cellSize) {
        return new LogoGrid(Math.max(1, viewWidth / cellSize));
    }

    /** Returns the number of lines for a number of logos. */
    int lineCount(int logoCount) {
        return (logoCount + this.columns - 1) / this.columns;
    }

    /** Returns the line of a logo. */
    int lineOf(int index) {
        return index / this.columns;
    }

    /** Returns the logo at a column of a line, or {@link #NO_LOGO}. */
    int logoAt(int column, int line, int logoCount) {
        if (column < 0 || column >= this.columns || line < 0) {
            return NO_LOGO;
        }
        int index = line * this.columns + column;
        return index < logoCount ? index : NO_LOGO;
    }

    /** Returns the logo to the right, which can be in the next line; the last one stays. */
    int right(int index, int logoCount) {
        return Math.min(index + 1, logoCount - 1);
    }

    /** Returns the logo to the left, which can be in the line before; the first one stays. */
    int left(int index) {
        return Math.max(index - 1, 0);
    }

    /**
     * Returns the logo below. Above the gap of a short last line that is the last logo, and in the
     * last line the logo stays.
     */
    int down(int index, int logoCount) {
        int below = index + this.columns;
        if (below < logoCount) {
            return below;
        }
        return lineOf(index) < lineCount(logoCount) - 1 ? logoCount - 1 : index;
    }

    /** Returns the logo above, or {@link #SEARCH_FIELD} from the first line. */
    int up(int index) {
        return index < this.columns ? SEARCH_FIELD : index - this.columns;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/sign/LogoGridTest.java
package net.dumbcode.projectnublar.client.sign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Ways through the logos of the sign screen: 14 logos in lines of 6, so the last line has 2. */
class LogoGridTest {
    private static final int LOGOS = 14;

    private final LogoGrid grid = new LogoGrid(6);

    @Test
    void theGridTakesTheColumnsThatFit() {
        assertEquals(6, LogoGrid.fitting(130, 20).columns());
        assertEquals(1, LogoGrid.fitting(10, 20).columns(), "a narrow view still has one");
    }

    @Test
    void anEmptySearchHasNoLine() {
        assertEquals(0, grid.lineCount(0));
        assertEquals(3, grid.lineCount(LOGOS));
        assertEquals(2, grid.lineCount(12));
    }

    @Test
    void downAboveAShortLineGoesToTheLastLogo() {
        assertEquals(7, grid.down(1, LOGOS));
        assertEquals(13, grid.down(7, LOGOS));
        assertEquals(13, grid.down(10, LOGOS), "nothing is straight below");
        assertEquals(12, grid.down(12, LOGOS), "the last line");
    }

    @Test
    void upFromTheFirstLineGoesToTheSearchField() {
        assertEquals(LogoGrid.SEARCH_FIELD, grid.up(5));
        assertEquals(0, grid.up(6));
    }

    @Test
    void leftAndRightGoOnInTheNextLineAndStopAtTheEnds() {
        assertEquals(6, grid.right(5, LOGOS));
        assertEquals(5, grid.left(6));
        assertEquals(13, grid.right(13, LOGOS));
        assertEquals(0, grid.left(0));
    }

    @Test
    void aClickBesideTheLastLogoHitsNothing() {
        assertEquals(13, grid.logoAt(1, 2, LOGOS));
        assertEquals(LogoGrid.NO_LOGO, grid.logoAt(2, 2, LOGOS));
        assertEquals(LogoGrid.NO_LOGO, grid.logoAt(6, 0, LOGOS));
        assertEquals(LogoGrid.NO_LOGO, grid.logoAt(-1, 0, LOGOS));
    }

    @Test
    void aGridNeedsAColumn() {
        assertThrows(IllegalArgumentException.class, () -> new LogoGrid(0));
    }
}
```

**Called from** the sign screen that F3.4 adds. `C/sequencer/screen/ListScroll.java` is package-private: move it to `nublar-gui` `gui.widget` and make it public, instead of writing a second scroll. Its constructor `(viewHeight, pitch, room)` already takes any line height.

**More tests.** With the 150 logos of the F3.4 acceptance: hold Down from the field to the last line; the focused logo is inside the view at every step.

---

## E6. Subtitles do not cover the speed and the key list

**What the player sees.** A player with subtitles on gets into a Jeep. "Jeep door closes", "Jeep starts" and "Jeep idles" come up in the lower right corner. Today they lie over the last lines of the key list and the top of the speed number. With this change the list stands above them, and the number stays whole.

**Why it beats the plan.** F4.3 does not mention subtitles (fault 1). The gun design already says that its own panel moves for them (`reports/Gun design spec for F4.7.md:1574`); both can use this class.

**Package.** F4.3 follow-up, then F4.7. **Rows.** LB-53, LB-416.

**State.** None. The two places depend on one vanilla option.

**Steps.** 1. Read `options.showSubtitles()`. 2. Off: all as today. 3. On: the disc stands 3 pixels lower, so the digits are below the first subtitle. The list stands above room for five subtitles.

**Formula.** Vanilla draws subtitle row r from `30 + 10 r` to `40 + 10 r` pixels above the lower edge (`SubtitleOverlay.extractRenderState`: middle at 35, half height 5, step 10). Digits reach 7 above the disc's middle, so the middle goes to `30 − 7 = 23`. A list of five lines is 49 high, so its top goes from 99 to `80 + 1 + 49 = 130`.

| Value | Start | Source |
| --- | --- | --- |
| Rows kept free | 5 | start value, a guess: door, start, idle and two sounds of the world |

**Config.** None: the vanilla option is the switch. The list does not move while subtitles come and go; a jumping list would be worse.

**Limit.** For a left-handed player in a window under 332 GUI pixels the disc stands higher (`VehicleHud.lift`) and a subtitle can still cross it.

**Cost.** Two comparisons per frame while riding.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/vehicle/SubtitleCorner.java
package net.dumbcode.projectnublar.client.vehicle;

/**
 * Keeps what a rider reads clear of vanilla's subtitles, which take the same lower right corner.
 * Vanilla draws the first one from 30 to 40 GUI pixels above the lower edge of the window, and each
 * further one 10 pixels higher.
 *
 * <p>All places are GUI pixels above the lower edge.
 */
final class SubtitleCorner {
    /** How many subtitles have room below the list. Start value. */
    static final int ROWS = 5;

    /** The lower edge of the first subtitle. */
    private static final int FIRST_ROW_BOTTOM = 30;

    private static final int ROW_STEP = 10;

    /** The free row of pixels between the subtitles and the list. */
    private static final int GAP = 1;

    private SubtitleCorner() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the top of a list at the right edge, so that its lines end above the subtitles.
     *
     * @param usualTop the top of the list without subtitles
     * @param listHeight the height of its lines
     * @param subtitles whether the player has subtitles on
     */
    static int listTop(int usualTop, int listHeight, boolean subtitles) {
        if (!subtitles) {
            return usualTop;
        }
        int clearOfRows = FIRST_ROW_BOTTOM + ROWS * ROW_STEP + GAP;
        return Math.max(usualTop, clearOfRows + listHeight);
    }

    /**
     * Returns the middle of a number near the corner, so that its digits end below the subtitles.
     *
     * @param usualMiddle the middle of the number without subtitles
     * @param halfHeight half the height of its digits
     * @param subtitles whether the player has subtitles on
     */
    static int numberMiddle(int usualMiddle, int halfHeight, boolean subtitles) {
        return subtitles ? Math.min(usualMiddle, FIRST_ROW_BOTTOM - halfHeight) : usualMiddle;
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/vehicle/SubtitleCornerTest.java
package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The vehicle HUD beside vanilla's subtitles. */
class SubtitleCornerTest {
    /** Five lines of 9 pixels, 10 apart. */
    private static final int DRIVER_LIST = 4 * KeyList.LINE_STEP + 9;

    private static final int DIGITS_HALF = 7;

    @Test
    void withoutSubtitlesNothingMoves() {
        assertEquals(
                VehicleHud.LIST_HEIGHT,
                SubtitleCorner.listTop(VehicleHud.LIST_HEIGHT, DRIVER_LIST, false));
        assertEquals(
                VehicleHud.DISC_INSET,
                SubtitleCorner.numberMiddle(VehicleHud.DISC_INSET, DIGITS_HALF, false));
    }

    @Test
    void theListEndsAboveFiveSubtitles() {
        int top = SubtitleCorner.listTop(VehicleHud.LIST_HEIGHT, DRIVER_LIST, true);
        assertEquals(130, top);
        assertTrue(top - DRIVER_LIST > 80, "the fifth subtitle ends at 80");
    }

    @Test
    void aListThatIsHighEnoughStays() {
        assertEquals(200, SubtitleCorner.listTop(200, DRIVER_LIST, true));
    }

    @Test
    void theDigitsEndBelowTheFirstSubtitleAndTheDiscStaysInTheWindow() {
        int middle = SubtitleCorner.numberMiddle(VehicleHud.DISC_INSET, DIGITS_HALF, true);
        assertEquals(30, middle + DIGITS_HALF);
        assertTrue(middle >= VehicleHud.DISC_RADIUS);
    }
}
```

**Called from** `C/vehicle/VehicleHud.java`, `listKeys` and `drawSpeed`:

```diff
+        boolean subtitles = minecraft.options.showSubtitles().get();
-        int y = graphics.guiHeight() - LIST_HEIGHT - up;
+        int listHeight = (lines.size() - 1) * KeyList.LINE_STEP + LINE_HEIGHT;   // LINE_HEIGHT = 9, as in KeyList
+        int y = graphics.guiHeight() - SubtitleCorner.listTop(LIST_HEIGHT, listHeight, subtitles) - up;

-        int y = graphics.guiHeight() - DISC_INSET - up;
+        int y = graphics.guiHeight() - up - SubtitleCorner.numberMiddle(
+                DISC_INSET, DIGIT_HEIGHT * DIGIT_SCALE / 2, subtitles);
```

**For F4.7.** The gun panel of a rider is planned 126 above the edge, "above the key list". With subtitles on the list's top is at 130, so the panel must take its place from `listTop` too.

**More tests.** Client GameTest with subtitles on: board a Jeep; the box of the list and the boxes of three subtitles do not meet.

---

## E7. A bite shows at the window's edge while a machine screen is open

**What the player sees.** The player sorts genes at the Sequencer and a raptor has got into the lab. At the first bite the edge of the whole window glows red and fades in half a second. The machine's own art does not change.

**Why it beats the plan.** Vanilla tilts the view when the player is hurt. Behind a large machine screen that is hardly seen; the hearts are dark behind it. In a dinosaur park this moment matters more than in vanilla. It only tells: it closes nothing and protects nobody.

**Package.** F1.10 follow-up, one place for all machine screens. **Rows.** LB-31, LB-32, LB-367.

**State.** None of its own: it reads vanilla's `hurtTime` and `hurtDuration` of the local player.

**Steps.** 1. After the tooltips, read `hurtTime`. 2. At 0 nothing draws. 3. Otherwise draw six frames of 3 pixels, each fainter than the one outside it.

**Formula.** `opacity = 0.5 × (hurtTime − partialTick) / hurtDuration`; strip s has `opacity × (6 − s) / 6`.

| Value | Start | Source |
| --- | --- | --- |
| Peak | 50 % at the outermost strip | start value, a guess |
| Length | 10 ticks | vanilla `LivingEntity.hurtDuration` |
| Depth | 18 GUI pixels, in slices of 3 | slices as in D309; start value, a guess |

**Accessibility.** Vanilla lets a player be hurt at most twice a second, below three flashes. With reduced motion the edge holds a steady 30 % and goes, with no fade.

**Config.** None proposed. A switch can join the BH.1 settings screen if the lead wants one.

**Cost.** 24 fills per frame for half a second after a hit; one comparison at other times.

```java
// file: common/src/main/java/net/dumbcode/projectnublar/client/machine/HurtEdge.java
package net.dumbcode.projectnublar.client.machine;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

/**
 * The red edge of the window that tells a player with a machine screen open that something hurts
 * them. It starts at its strongest and fades with vanilla's own hurt time.
 */
final class HurtEdge {
    /** The number of frames inside one another, each fainter than the one around it. */
    static final int STRIPS = 6;

    /** The width of one frame in GUI pixels. */
    static final int STRIP_PIXELS = 3;

    /** The opacity of the outermost frame at the moment of the hit. Start value. */
    static final float PEAK_OPACITY = 0.5F;

    /** The steady opacity with reduced motion. Start value. */
    static final float STILL_OPACITY = 0.3F;

    private static final int RED = 0xB01010;

    private HurtEdge() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the opacity of the outermost frame, 0 when nothing shows.
     *
     * @param hurtTicks the ticks that vanilla still shows the hit, 0 for none
     * @param hurtDurationTicks the ticks that it showed at first
     * @param partialTick the part of the running tick, 0 to 1
     * @param reducedMotion whether the player wants no fades
     */
    static float opacity(
            int hurtTicks, int hurtDurationTicks, float partialTick, boolean reducedMotion) {
        if (hurtTicks <= 0 || hurtDurationTicks <= 0) {
            return 0;
        }
        if (reducedMotion) {
            return STILL_OPACITY;
        }
        float share = (hurtTicks - partialTick) / hurtDurationTicks;
        return PEAK_OPACITY * Math.clamp(share, 0.0F, 1.0F);
    }

    /**
     * Returns the opacity of one frame.
     *
     * @param opacity the opacity of the outermost frame
     * @param strip the number of the frame from the outside, 0 to {@link #STRIPS} - 1
     */
    static float stripOpacity(float opacity, int strip) {
        return opacity * (STRIPS - strip) / STRIPS;
    }

    /**
     * Draws the edge over everything else of the frame.
     *
     * @param graphics the graphics of the frame
     * @param opacity the opacity of the outermost frame; nothing is drawn at 0
     */
    static void extract(GuiGraphicsExtractor graphics, float opacity) {
        if (opacity <= 0) {
            return;
        }
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        graphics.nextStratum();
        for (int strip = 0; strip < STRIPS; strip++) {
            int outer = strip * STRIP_PIXELS;
            int inner = outer + STRIP_PIXELS;
            int colour = ARGB.color(stripOpacity(opacity, strip), RED);
            graphics.fill(outer, outer, width - outer, inner, colour);
            graphics.fill(outer, height - inner, width - outer, height - outer, colour);
            graphics.fill(outer, inner, inner, height - inner, colour);
            graphics.fill(width - inner, inner, width - outer, height - inner, colour);
        }
    }
}
```

```java
// file: common/src/test/java/net/dumbcode/projectnublar/client/machine/HurtEdgeTest.java
package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The red window edge after a hit. */
class HurtEdgeTest {
    private static final float EXACT = 1.0e-6F;

    @Test
    void nothingShowsWhileNothingHurts() {
        assertEquals(0, HurtEdge.opacity(0, 10, 0.5F, false), EXACT);
        assertEquals(0, HurtEdge.opacity(0, 0, 0, false), EXACT, "never hurt so far");
        assertEquals(0, HurtEdge.opacity(0, 10, 0, true), EXACT);
    }

    @Test
    void theEdgeFadesWithVanillasHurtTime() {
        assertEquals(0.5F, HurtEdge.opacity(10, 10, 0, false), EXACT);
        assertEquals(0.25F, HurtEdge.opacity(5, 10, 0, false), EXACT);
        assertEquals(0, HurtEdge.opacity(1, 10, 1, false), EXACT);
    }

    @Test
    void reducedMotionHoldsOneOpacity() {
        assertEquals(HurtEdge.STILL_OPACITY, HurtEdge.opacity(10, 10, 0, true), EXACT);
        assertEquals(HurtEdge.STILL_OPACITY, HurtEdge.opacity(1, 10, 0.9F, true), EXACT);
    }

    @Test
    void eachStripIsFainterThanTheOneOutsideIt() {
        assertEquals(0.5F, HurtEdge.stripOpacity(0.5F, 0), EXACT);
        for (int strip = 1; strip < HurtEdge.STRIPS; strip++) {
            float inside = HurtEdge.stripOpacity(0.5F, strip);
            assertTrue(inside < HurtEdge.stripOpacity(0.5F, strip - 1));
            assertTrue(inside > 0);
        }
    }
}
```

**Called from** `C/machine/MachineScreen.java:224`, at the end of `extractRenderState`. The `partialTick` of a screen is the length of a frame, so the part of the tick comes from the delta tracker:

```diff
         extractWidgetTooltip(graphics, mouseX, mouseY);
+        LocalPlayer player = this.minecraft.player;
+        if (player != null && player.hurtTime > 0) {
+            float tickShare = this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
+            HurtEdge.extract(graphics, HurtEdge.opacity(player.hurtTime, player.hurtDuration,
+                    tickShare, MotionSettings.reducedMotion()));
+        }
```

A screen that draws after `super.extractRenderState` would lie over the edge; the edge is at the window's border, where no machine draws. The two generator screens are no `MachineScreen` and need the same lines.

**More tests.** Client GameTest: open the Sequencer, hurt the player, take the frame: the corner pixel is redder than before; 11 ticks later it is as before.

---

## Decisions for the lead

1. **E1, a covered panel.** Its power dot, or nothing? Recommendation: the dot, so no machine seems to have no panel.
2. **E1, Incubator rows.** One row per egg in the bed, or nine rows always as today? Recommendation: one row per egg, no row for an empty place.
3. **E4, order wheel.** Does letting go of the use key over a slot also pick it, beside the click? Recommendation: yes, and letting go in the middle changes nothing.
4. **E7, red window edge.** Add it to all machine screens? Recommendation: yes, at 50 % for half a second, with the steady form for reduced motion.
5. **Skeleton exhibit (LB-283, LB-285, no design here).** Should the player put a found skeleton together once by swapping pieces, when the skeletal builder of the Unassigned list is planned? Recommendation: yes, once per skeleton and never as a step of the lab.
