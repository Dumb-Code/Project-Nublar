package net.dumbcode.projectnublar.clientgametest;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * One file for a judge with some pictures of a scene in a fixed order, each cut to its middle. A
 * scene fills the cells by name, in any order, and can fill one again: the last picture stays. A
 * cell that stays empty is a fault, and it shows the empty field, so the others are not lost.
 */
final class JudgeSheet {
    static final int CELL_WIDTH = 640;
    static final int CELL_HEIGHT = 420;

    private final String name;
    private final FrameSheet frames;
    private final Map<String, Cell> cells = new LinkedHashMap<>();

    /**
     * Makes an empty sheet whose cells are cut to {@value #CELL_WIDTH} by {@value #CELL_HEIGHT}
     * pixels.
     *
     * @param name the name of its file
     * @param columns the cells in one line
     * @param cells the names of the cells, from left to right and from the top line down
     */
    JudgeSheet(String name, int columns, List<String> cells) {
        this(name, columns, cells, CELL_WIDTH, CELL_HEIGHT);
    }

    /** As above, with cells of another size. */
    JudgeSheet(String name, int columns, List<String> cells, int width, int height) {
        this.name = name;
        this.frames = new FrameSheet(columns, width, height);
        for (String cell : cells) {
            this.cells.put(cell, new Cell(this.frames.next()));
        }
    }

    /** Makes an empty sheet that shows each picture whole. */
    static JudgeSheet whole(String name, int columns, List<String> cells) {
        return new JudgeSheet(
                name, columns, cells, VehicleScene.PICTURE_WIDTH, VehicleScene.PICTURE_HEIGHT);
    }

    /** Moves the cut of every cell as near to this pixel of a picture as can be. */
    JudgeSheet aim(int x, int y) {
        this.frames.aim(x, y);
        return this;
    }

    /** Returns the reader of the picture for a cell. */
    Consumer<NativeImage> cell(String cell) {
        MachineAssemblyClientGameTest.require(
                this.cells.containsKey(cell), this.name + " has no cell " + cell);
        return this.cells.get(cell);
    }

    /** Writes the file, after the drives that fill it. GameTest thread. */
    void save(VehicleScene scene) {
        List<String> empty =
                this.cells.entrySet().stream()
                        .filter(entry -> !entry.getValue().isFilled)
                        .map(Map.Entry::getKey)
                        .toList();
        scene.check(empty.isEmpty(), this.name + " lacks the pictures " + empty);
        for (String cell : empty) {
            CompletableFuture<Void> picture =
                    scene.context.computeOnClient(client ->
                            VehicleScene.shoot(client, VehicleRun.END_OF_TICK, cell(cell)));
            scene.finish(List.of(picture));
        }
        this.frames.save(this.name);
    }

    /** One place of the sheet. Client thread. */
    private static final class Cell implements Consumer<NativeImage> {
        private final Consumer<NativeImage> place;
        private boolean isFilled;

        Cell(Consumer<NativeImage> place) {
            this.place = place;
        }

        @Override
        public void accept(NativeImage image) {
            this.place.accept(image);
            this.isFilled = true;
        }
    }
}
