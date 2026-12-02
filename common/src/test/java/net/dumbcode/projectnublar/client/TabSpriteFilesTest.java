package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.gui.widget.TabBarWidget;
import org.junit.jupiter.api.Test;

/**
 * The linked-machine tab sprites (G2): each of the four machines has an active and an inactive
 * tab sprite in the mod, at the size {@link TabBarWidget} draws them. They are the 8 files of the
 * assets repository's {@code guis/tabs/}, copied unchanged. A missing GUI sprite draws the
 * purple-black "missing" texture without a crash, so only this test catches it.
 */
class TabSpriteFilesTest {

    private static final String SPRITE_FOLDER =
            "/assets/projectnublar/textures/gui/sprites/machine/";
    private static final List<String> MACHINES =
            List.of("processor", "sequencer", "egg_printer", "incubator");

    @Test
    void everyMachineHasBothTabSprites() throws IOException {
        List<String> problems = new ArrayList<>();
        for (String machine : MACHINES) {
            checkSize("tab_" + machine + "_active", TabBarWidget.OPEN_HEIGHT, problems);
            checkSize("tab_" + machine + "_inactive", TabBarWidget.CLOSED_HEIGHT, problems);
        }
        assertEquals(List.of(), problems);
    }

    private static void checkSize(String name, int height, List<String> problems)
            throws IOException {
        String path = SPRITE_FOLDER + name + ".png";
        try (InputStream in = TabSpriteFilesTest.class.getResourceAsStream(path)) {
            if (in == null) {
                problems.add("no file " + path);
                return;
            }
            BufferedImage image = ImageIO.read(in);
            if (image == null) {
                problems.add(path + " is not an image");
            } else if (image.getWidth() != TabBarWidget.TAB_WIDTH
                    || image.getHeight() != height) {
                problems.add(path + ": " + image.getWidth() + "x" + image.getHeight() + ", not "
                        + TabBarWidget.TAB_WIDTH + "x" + height);
            }
        }
    }
}
