import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Writes a finished mod jar again in fewer bytes: small PNG files, the strongest normal packing of
 * each file, and no folder entries. No file is left out and none has other content, apart from the
 * form of the PNG files ({@link SmallPng}).
 */
public final class SmallJar {
    /**
     * The skin layers that {@code SparseLayer} reads. It drops clear pixels, so their colour can go.
     * The game draws a base, an eyelid and a glow file as it is, so those stay exact.
     */
    private static final Pattern LAYER =
            Pattern.compile("assets/projectnublar/textures/entity/(?!vehicle/).*\\.png");

    private static final Pattern DRAWN_AS_IT_IS =
            Pattern.compile(".*(/base\\.png|/eyelids\\.png|/glow/.*)");

    private SmallJar() {
        throw new AssertionError("No instances");
    }

    /**
     * Writes the jar again at its place.
     *
     * @param jar the finished jar
     * @return the size of the jar, and of each kind of content in it, for the build log
     * @throws IOException if the jar cannot be read or written
     * @throws IllegalStateException if a picture would change
     */
    public static String rewrite(Path jar) throws IOException {
        List<Packed> files;
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            List<ZipEntry> entries = new ArrayList<>(zip.stream().map(ZipEntry.class::cast).toList());
            entries.removeIf(ZipEntry::isDirectory);
            files = entries.parallelStream().map(entry -> pack(zip, entry)).toList();
        }
        Path copy = jar.resolveSibling(jar.getFileName() + ".small");
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(copy))) {
            out.setLevel(Deflater.BEST_COMPRESSION);
            for (Packed file : files) {
                out.putNextEntry(file.entry());
                out.write(file.content());
                out.closeEntry();
            }
        }
        Files.move(copy, jar, StandardCopyOption.REPLACE_EXISTING);
        return report(jar, files);
    }

    private static Packed pack(ZipFile zip, ZipEntry old) {
        String name = old.getName();
        try {
            byte[] content = zip.getInputStream(old).readAllBytes();
            if (name.endsWith(".png")) {
                boolean isLayer =
                        LAYER.matcher(name).matches() && !DRAWN_AS_IT_IS.matcher(name).matches();
                content = SmallPng.of(content, isLayer, name);
            }
            int packed = deflate(content, true).length;
            CRC32 sum = new CRC32();
            sum.update(content);
            ZipEntry entry = new ZipEntry(name);
            entry.setTimeLocal(old.getTimeLocal());
            entry.setMethod(packed < content.length ? ZipEntry.DEFLATED : ZipEntry.STORED);
            entry.setSize(content.length);
            // With the three numbers known, no extra record follows the file.
            entry.setCompressedSize(Math.min(packed, content.length));
            entry.setCrc(sum.getValue());
            return new Packed(entry, content);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + name, exception);
        }
    }

    static byte[] deflate(byte[] content, boolean forZip) {
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION, forZip);
        try {
            deflater.setInput(content);
            deflater.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[1 << 16];
            while (!deflater.finished()) {
                out.write(buffer, 0, deflater.deflate(buffer));
            }
            return out.toByteArray();
        } finally {
            deflater.end();
        }
    }

    private static String report(Path jar, List<Packed> files) throws IOException {
        Map<String, Long> kinds = new TreeMap<>();
        for (Packed file : files) {
            kinds.merge(kindOf(file.entry().getName()), file.entry().getCompressedSize(), Long::sum);
        }
        StringBuilder text = new StringBuilder(
                "%s: %.2f MB".formatted(jar.getFileName(), Files.size(jar) / 1e6));
        kinds.forEach((kind, size) -> text.append(", %s %.2f".formatted(kind, size / 1e6)));
        return text.toString();
    }

    private static String kindOf(String name) {
        if (name.endsWith(".class")) {
            return "code";
        }
        if (name.endsWith(".ogg")) {
            return "sounds";
        }
        if (name.contains("/textures/entity/")) {
            return "skins";
        }
        return name.contains("/animations/") ? "animations" : "other";
    }

    /** A file of the new jar. */
    private record Packed(ZipEntry entry, byte[] content) {}
}
