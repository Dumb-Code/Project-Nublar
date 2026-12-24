package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

/**
 * A resource pack with files that the mod lacks. The game loads it as a player's own pack, over the
 * files of the mod, and forgets it at the restore. GameTest thread only.
 */
final class TestPack {
    private static final int RELOAD_TIMEOUT_TICKS = 6000;
    private static final String NAME = "nublar-test-";

    private final Map<Identifier, byte[]> files = new TreeMap<>();

    /** Adds a file. */
    TestPack with(Identifier file, byte[] content) {
        require(this.files.put(file, content) == null, "Two files " + file);
        return this;
    }

    /** Adds a picture as a PNG file. */
    TestPack with(Identifier file, BufferedImage picture) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            require(ImageIO.write(picture, "png", bytes), "No PNG writer for " + file);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot write " + file, exception);
        }
        return with(file, bytes.toByteArray());
    }

    /** Returns a file that the game has now. Client thread only. */
    static byte[] read(Minecraft client, Identifier file) {
        try (InputStream stream = client.getResourceManager().getResourceOrThrow(file).open()) {
            return stream.readAllBytes();
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + file, exception);
        }
    }

    /** Loads the resources again with this pack on top, and once more without it at the restore. */
    Restore select(ClientGameTestContext context) {
        List<String> before =
                context.computeOnClient(
                        client -> List.copyOf(client.getResourcePackRepository().getSelectedIds()));
        Path pack = context.computeOnClient(this::write);
        Restore restore =
                () -> {
                    try {
                        reload(context, before, "");
                    } finally {
                        delete(pack);
                    }
                };
        try {
            reload(context, before, "file/" + pack.getFileName());
        } catch (RuntimeException | AssertionError failure) {
            restore.close();
            throw failure;
        }
        return restore;
    }

    /** Loads the resources again with the packs that are selected now, as F3 + T does. */
    static void reload(ClientGameTestContext context) {
        List<String> packs =
                context.computeOnClient(
                        client -> List.copyOf(client.getResourcePackRepository().getSelectedIds()));
        reload(context, packs, "");
    }

    private static void reload(ClientGameTestContext context, List<String> packs, String added) {
        CompletableFuture<Void> reload =
                context.computeOnClient(client -> {
                    var repository = client.getResourcePackRepository();
                    repository.reload();
                    repository.setSelected(packs);
                    require(
                            added.isEmpty() || repository.addPack(added),
                            "Could not select the resource pack " + added);
                    return client.reloadResourcePacks();
                });
        context.waitFor(client -> reload.isDone(), RELOAD_TIMEOUT_TICKS);
        reload.join();
        context.waitFor(client -> client.gui.overlay() == null, RELOAD_TIMEOUT_TICKS);
        context.runOnClient(client ->
                require(
                        added.isEmpty()
                                || client.getResourcePackRepository()
                                        .getSelectedIds()
                                        .contains(added),
                        "The game dropped the resource pack " + added));
    }

    private Path write(Minecraft client) {
        var version = SharedConstants.getCurrentVersion().packVersion(PackType.CLIENT_RESOURCES);
        String format = "[" + version.major() + "," + version.minor() + "]";
        String about =
                """
                {"pack":{"description":"Nublar client GameTest","min_format":%s,"max_format":%s}}
                """
                        .formatted(format, format);
        try {
            Path pack = Files.createTempFile(client.getResourcePackDirectory(), NAME, ".zip");
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(pack))) {
                write(zip, "pack.mcmeta", about.getBytes(StandardCharsets.UTF_8));
                for (Map.Entry<Identifier, byte[]> file : this.files.entrySet()) {
                    Identifier id = file.getKey();
                    write(zip, "assets/" + id.getNamespace() + "/" + id.getPath(), file.getValue());
                }
            }
            return pack;
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot write a resource pack", exception);
        }
    }

    private static void write(ZipOutputStream zip, String path, byte[] content) throws IOException {
        zip.putNextEntry(new ZipEntry(path));
        zip.write(content);
        zip.closeEntry();
    }

    private static void delete(Path pack) {
        try {
            Files.deleteIfExists(pack);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot delete " + pack, exception);
        }
    }
}
