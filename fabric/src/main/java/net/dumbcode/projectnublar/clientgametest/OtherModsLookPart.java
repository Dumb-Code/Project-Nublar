package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.ANSWER_TICKS;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.SPOT;
import static net.dumbcode.projectnublar.clientgametest.OtherModsRig.note;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.dumbcode.projectnublar.clientgametest.Pictures.Pixel;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * The mods that change how the world is drawn: connected glass, light in the hand, the textures of
 * animals, and the settings screens of Sodium. GameTest thread only.
 */
final class OtherModsLookPart {
    private static final List<String> GLASS = List.of("continuity", "moreculling");
    private static final List<String> TORCH = List.of("lambdynlights");
    private static final List<String> TEXTURES =
            List.of("entity_texture_features", "entity_model_features");

    /** The wall is three blocks wide and high; an Incubator can stand west of it, against it. */
    private static final BlockPos WALL = SPOT.offset(1, 0, 0);

    private static final int WALL_BLOCKS = 3;

    /** The glass has its frame in the outer pixel of a face: this is the middle of that pixel. */
    private static final double FRAME = 1 / 32.0;

    /** A colour distance over all channels, of 765, at which two pixels are two things. */
    private static final int OTHER_COLOUR = 30;

    /** The least growth of the mean brightness, of 255, that counts as light from a torch. */
    private static final double MIN_LIGHT = 2;

    private static final int LIGHT_TICKS = 40;
    private static final int RELOAD_TICKS = 6000;
    private static final int MIN_BODY_PIXELS = 5000;
    private static final double MIN_BODY_SHARE = 0.01;
    private static final int PAGE_TICKS = 5;
    private static final String SODIUM = "net.caffeinemc.mods.sodium.client.";

    private final OtherModsRig rig;

    OtherModsLookPart(OtherModsRig rig) {
        this.rig = rig;
    }

    void play() {
        this.rig.part(GLASS, "glass_wall", this::glass);
        this.rig.part(TORCH, "torch_on_stone", () -> torch("stone", () -> stone()));
        this.rig.part(TORCH, "torch_on_cow", () -> torch("cow", () -> animal(EntityTypes.COW)));
        this.rig.part(
                TORCH,
                "torch_on_incubator",
                () ->
                        torch(
                                "incubator",
                                () -> this.rig.place(OtherModsThing.INCUBATOR, SPOT, false)));
        this.rig.part(
                TORCH,
                "torch_on_velociraptor",
                () -> torch("velociraptor", () -> animal(EntityInit.VELOCIRAPTOR.get())));
        this.rig.part(TEXTURES, "cow", () -> texture(EntityTypes.COW));
        for (EntityType<?> type : EntityInit.dinosaurTypes()) {
            this.rig.part(TEXTURES, path(type), () -> texture(type));
        }
        this.rig.part(List.of("sodium"), "settings", this::settings);
    }

    private static String path(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
    }

    // The glass wall.

    private void glass() {
        try (Restore _ = this.rig.window(OtherModsRig.WINDOW);
                Restore _ = connectedGlass()) {
            this.rig.input.gameMode(GameType.SPECTATOR);
            this.rig.runOnServer(level -> {
                for (BlockPos pos : BlockPos.betweenClosed(-10, -60, 8, 20, -52, 8)) {
                    level.setBlockAndUpdate(
                            pos, Blocks.CONCRETE.pick(DyeColor.BLUE).defaultBlockState());
                }
                for (BlockPos pos :
                        BlockPos.betweenClosed(
                                WALL, WALL.offset(WALL_BLOCKS - 1, WALL_BLOCKS - 1, 0))) {
                    level.setBlockAndUpdate(pos, Blocks.GLASS.defaultBlockState());
                }
            });
            this.rig.input.stand(
                    Vec3.atBottomCenterOf(WALL.offset(1, 0, -4)),
                    Vec3.atCenterOf(WALL.offset(1, 1, 0)));
            try (Restore _ = this.rig.hiddenHud()) {
                Seam alone = seam("glass_alone");
                this.rig.place(OtherModsThing.INCUBATOR, SPOT, false);
                Seam beside = seam("glass_beside_incubator");
                note("glass wall alone {}, beside an Incubator {}", alone, beside);
                this.rig.check(
                        alone.isConnected() == beside.isConnected(),
                        "the Incubator changed the glass wall beside it");
                this.rig.check(
                        alone.isConnected() || !OtherModsRig.isLoaded("continuity"),
                        "the control is not connected: glass beside glass");
            }
        }
    }

    /** Reads the frame of the glass at the wall's outer edge and at a seam inside the wall. */
    private Seam seam(String picture) {
        this.rig.world.getConnection().waitForChunksRender();
        this.rig.context.waitTicks(ANSWER_TICKS);
        BufferedImage image = Pictures.read(this.rig.picture(picture));
        Vec3 corner = Vec3.atLowerCornerOf(WALL);
        double middle = 1.45;
        int edge = this.rig.colourAt(image, corner.add(WALL_BLOCKS - FRAME, middle, 0));
        int seam = this.rig.colourAt(image, corner.add(2 - FRAME, middle, 0));
        return new Seam(edge, seam);
    }

    private static int distance(int first, int second) {
        int total = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            total += Math.abs((first >> shift & 0xFF) - (second >> shift & 0xFF));
        }
        return total;
    }

    /** Turns on the pack with connected glass that Continuity brings, until the restore. */
    private Restore connectedGlass() {
        if (!OtherModsRig.isLoaded("continuity")) {
            return () -> {};
        }
        List<String> packs =
                this.rig.context.computeOnClient(client ->
                        client.getResourcePackRepository().getAvailableIds().stream()
                                .filter(id -> id.contains("continuity") && id.endsWith("default"))
                                .toList());
        require(packs.size() == 1, "Continuity's own pack is not one: " + packs);
        String pack = packs.getFirst();
        reloadPacks(pack, true);
        return () -> reloadPacks(pack, false);
    }

    private void reloadPacks(String pack, boolean isOn) {
        CompletableFuture<Void> reload =
                this.rig.context.computeOnClient(client -> {
                    var repository = client.getResourcePackRepository();
                    require(
                            isOn ? repository.addPack(pack) : repository.removePack(pack),
                            "The pack " + pack + " did not change");
                    return client.reloadResourcePacks();
                });
        this.rig.context.waitFor(
                client -> reload.isDone() && client.gui.overlay() == null, RELOAD_TICKS);
        note("resource pack {} is on: {}", pack, isOn);
    }

    // The torch.

    private void stone() {
        this.rig.runOnServer(level -> {
            for (BlockPos pos : BlockPos.betweenClosed(SPOT.west(), SPOT.above())) {
                level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            }
        });
    }

    private void animal(EntityType<?> type) {
        OtherModsAnimals.spawnStill(this.rig, type, Vec3.atBottomCenterOf(SPOT));
    }

    /**
     * Compares two pictures at midnight, without and with a torch in the hand, in the pixels that
     * the thing covers: the ones in which two pictures by day differ, without and with the thing.
     */
    private void torch(String what, Runnable stage) {
        this.rig.input.gameMode(GameType.CREATIVE);
        try (Restore _ = this.rig.window(OtherModsRig.WINDOW);
                Restore _ = this.rig.hiddenHud()) {
            view();
            BufferedImage empty = picture("torch_" + what + "_empty");
            stage.run();
            view();
            List<Pixel> body = Pictures.changedPixels(empty, picture("torch_" + what + "_day"));
            require(body.size() >= MIN_BODY_PIXELS, "The picture shows no " + what);
            this.rig.input.command("time set midnight");
            double dark = brightness(picture("torch_" + what + "_off"), body);
            this.rig.input.give(Map.of(0, new ItemStack(Items.TORCH)));
            this.rig.input.select(0);
            double lit = brightness(picture("torch_" + what + "_on"), body);
            note("torch beside the {}: brightness {} without, {} with", what, dark, lit);
            this.rig.check(
                    lit - dark >= MIN_LIGHT, "a torch in the hand does not light the " + what);
        }
    }

    private void view() {
        this.rig.input.stand(
                Vec3.atBottomCenterOf(SPOT).add(0, 0, -3),
                Vec3.atBottomCenterOf(SPOT).add(0, 0.8, 0));
    }

    private BufferedImage picture(String name) {
        this.rig.context.waitTicks(LIGHT_TICKS);
        this.rig.world.getConnection().waitForChunksRender();
        return Pictures.read(this.rig.picture(name));
    }

    private static double brightness(BufferedImage image, List<Pixel> places) {
        long total = 0;
        for (Pixel place : places) {
            int pixel = image.getRGB(place.x(), place.y());
            total += (pixel >> 16 & 0xFF) + (pixel >> 8 & 0xFF) + (pixel & 0xFF);
        }
        return total / 3.0 / places.size();
    }

    // The textures of the animals.

    private void texture(EntityType<?> type) {
        this.rig.input.gameMode(GameType.SPECTATOR);
        this.rig.runOnServer(level -> {
            Block wall = Blocks.CONCRETE.pick(DyeColor.LIGHT_BLUE);
            for (BlockPos pos : BlockPos.betweenClosed(-14, -60, 12, 26, -51, 12)) {
                level.setBlockAndUpdate(pos, wall.defaultBlockState());
            }
        });
        Vec3 feet = Vec3.atBottomCenterOf(SPOT);
        try (Restore _ = this.rig.window(OtherModsRig.WINDOW);
                Restore _ = this.rig.hiddenHud()) {
            double height = type.getDimensions().height();
            Vec3 eyes = feet.add(-height, 0, -2 - 2.5 * height);
            this.rig.input.stand(eyes, feet.add(0, height / 2, 0));
            this.rig.world.getConnection().waitForChunksRender();
            this.rig.context.waitTicks(ANSWER_TICKS);
            BufferedImage empty = Pictures.read(this.rig.picture("no_" + path(type)));
            UUID id = OtherModsAnimals.spawnStill(this.rig, type, feet);
            this.rig.context.waitTicks(ANSWER_TICKS);
            BufferedImage drawn = Pictures.read(this.rig.picture("look_" + path(type)));
            int changed = Pictures.changedPixels(empty, drawn).size();
            double share = changed / (double) (drawn.getWidth() * drawn.getHeight());
            int missing = missingTexture(drawn);
            note(
                    "look {} covers {} of the picture, {} pixels of the missing texture ({})",
                    path(type),
                    share,
                    missing,
                    id);
            this.rig.check(share >= MIN_BODY_SHARE, "the picture shows no " + path(type));
            this.rig.check(missing == 0, path(type) + " has pixels of the missing texture");
        }
    }

    /** Counts the pixels in a shade of the magenta of the missing texture. */
    private static int missingTexture(BufferedImage image) {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int pixel = image.getRGB(x, y);
                int red = pixel >> 16 & 0xFF;
                int green = pixel >> 8 & 0xFF;
                int blue = pixel & 0xFF;
                if (red > 100 && Math.abs(red - blue) < 12 && green * 6 < red) {
                    count++;
                }
            }
        }
        return count;
    }

    // The settings screens.

    /** Goes to the video settings as a player does, then opens each page of each mod there. */
    private void settings() {
        this.rig.place(OtherModsThing.INCUBATOR, SPOT, true);
        try (Restore _ = this.rig.window(OtherModsRig.WINDOW)) {
            this.rig.context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
            this.rig.context.waitForScreen(PauseScreen.class);
            this.rig.context.clickScreenButton("menu.options");
            this.rig.context.waitTicks(PAGE_TICKS);
            this.rig.context.clickScreenButton("options.video");
            this.rig.context.waitTicks(PAGE_TICKS);
            String screen = this.rig.screenName();
            note("the video settings are {}", screen);
            this.rig.check(
                    screen.startsWith(SODIUM),
                    "the button does not open Sodium's screen: " + screen);
            this.rig.picture("sodium_settings");
            List<Object> pages = pages();
            this.rig.check(!pages.isEmpty(), "Sodium has no page");
            for (int i = 0; i < pages.size(); i++) {
                openPage(pages.get(i), i);
            }
            this.rig.closeScreens();
            this.rig.context.waitTicks(ANSWER_TICKS);
            this.rig.context.runOnClient(client -> {
                require(client.gui.screen() == null, "A settings screen stays open");
                require(
                        client.level.getBlockState(SPOT).is(OtherModsThing.INCUBATOR.block()),
                        "The world lost its Incubator behind the settings");
            });
        }
    }

    private List<Object> pages() {
        return this.rig.context.computeOnClient(client -> {
            Object config = OtherModsApi.readStatic(SODIUM + "config.ConfigManager", "CONFIG");
            List<Object> found = new ArrayList<>();
            for (Object mod : (List<?>) OtherModsApi.call(config, "getModOptions")) {
                for (Object page : (List<?>) OtherModsApi.call(mod, "pages")) {
                    // The other kind of page is a link to a screen of the mod itself.
                    if (OtherModsApi.isA(page, SODIUM + "config.structure.OptionPage")) {
                        note(
                                "settings page {} of {}",
                                ((Component) OtherModsApi.call(page, "name")).getString(),
                                OtherModsApi.call(mod, "name"));
                        found.add(page);
                    }
                }
            }
            return found;
        });
    }

    private void openPage(Object page, int index) {
        this.rig.context.runOnClient(client -> {
            Screen parent = client.gui.screen();
            client.gui.setScreen(
                    (Screen)
                            OtherModsApi.callStatic(
                                    SODIUM + "gui.VideoSettingsScreen",
                                    "createScreen",
                                    parent,
                                    page));
        });
        this.rig.context.waitTicks(PAGE_TICKS);
        String screen = this.rig.screenName();
        this.rig.check(screen.startsWith(SODIUM), "page " + index + " opened " + screen);
        this.rig.picture("sodium_page_" + index);
        this.rig.context.getInput().pressKey(GLFW.GLFW_KEY_ESCAPE);
        this.rig.context.waitTicks(PAGE_TICKS);
    }

    /** The colours of the glass frame at the edge of the wall and at a seam inside it. */
    private record Seam(int edge, int seam) {
        boolean isConnected() {
            return distance(this.edge, this.seam) > OTHER_COLOUR;
        }

        @Override
        public String toString() {
            return String.format(
                    "%s (edge #%06X, seam #%06X)",
                    isConnected() ? "connected" : "not connected", this.edge, this.seam);
        }
    }
}
