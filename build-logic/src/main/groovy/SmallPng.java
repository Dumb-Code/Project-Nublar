import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;
import javax.imageio.ImageIO;

/**
 * Writes a PNG file again in fewer bytes. The size of the picture and every pixel that shows stay as
 * they are: the result is read back by another decoder and compared, and a difference stops the
 * build.
 */
final class SmallPng {
    private static final byte[] SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final int HEADER_AT = SIGNATURE.length + 8;
    private static final int TYPE_RGB = 2;
    private static final int TYPE_PALETTE = 3;
    private static final int TYPE_RGBA = 6;
    private static final int MAX_PALETTE = 256;
    private static final int FILTERS = 5;

    /** Above this many pixels a palette always won, so the slow forms are not tried. */
    private static final int SMALL_PICTURE = 256 * 256;

    private SmallPng() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the shortest form that this class finds, or the file itself.
     *
     * @param file a PNG file; bytes after its end part are left out
     * @param clearsHidden whether the colour of a fully clear pixel may go; false keeps it exact
     * @param name the file's name, for the error text
     * @throws IOException if the file cannot be read
     * @throws IllegalStateException if the new file has other pixels
     */
    static byte[] of(byte[] file, boolean clearsHidden, String name) throws IOException {
        byte[] png = upToItsEnd(file);
        ByteBuffer header = ByteBuffer.wrap(png, HEADER_AT, 13);
        int width = header.getInt();
        int height = header.getInt();
        boolean isRgba = header.get() == 8 && header.get() == TYPE_RGBA;
        boolean isInterlaced = png[HEADER_AT + 12] != 0;
        byte[] rows = inflate(dataOf(png), name);
        byte[] best = shorter(png, withData(png, rows));
        if (isRgba && !isInterlaced) {
            int[] pixels = pixelsOf(rows, width, height);
            if (clearsHidden) {
                for (int i = 0; i < pixels.length; i++) {
                    pixels[i] = pixels[i] >>> 24 == 0 ? 0 : pixels[i];
                }
            }
            byte[] indexed = withPalette(pixels, width, height);
            best = shorter(best, indexed);
            if (indexed == null || pixels.length <= SMALL_PICTURE) {
                best = shorter(best, withColours(pixels, width, height));
            }
        }
        if (best != png) {
            check(png, best, clearsHidden, name);
        }
        return best;
    }

    private static byte[] shorter(byte[] first, byte[] second) {
        return second != null && second.length < first.length ? second : first;
    }

    /** Compares with the JDK's own PNG reader, which shares no code with this class. */
    private static void check(byte[] before, byte[] after, boolean clearsHidden, String name)
            throws IOException {
        BufferedImage old = ImageIO.read(new ByteArrayInputStream(before));
        BufferedImage now = ImageIO.read(new ByteArrayInputStream(after));
        if (old.getWidth() != now.getWidth() || old.getHeight() != now.getHeight()) {
            throw new IllegalStateException("The small copy has another size: " + name);
        }
        for (int y = 0; y < old.getHeight(); y++) {
            for (int x = 0; x < old.getWidth(); x++) {
                int was = old.getRGB(x, y);
                int is = now.getRGB(x, y);
                boolean isHidden = clearsHidden && was >>> 24 == 0 && is >>> 24 == 0;
                if (was != is && !isHidden) {
                    throw new IllegalStateException(
                            "The small copy has another pixel at %d, %d: %s".formatted(x, y, name));
                }
            }
        }
    }

    /** One index for each pixel, or null for a picture of more than 256 colours. */
    private static byte[] withPalette(int[] pixels, int width, int height) throws IOException {
        Map<Integer, Integer> places = new LinkedHashMap<>();
        // The clear and half-clear colours go first: the list of alphas ends with the last of them.
        for (boolean isSolid : new boolean[] {false, true}) {
            int last = 0;
            boolean hasLast = false;
            for (int pixel : pixels) {
                if ((!hasLast || pixel != last) && (pixel >>> 24 == 0xFF) == isSolid) {
                    places.putIfAbsent(pixel, places.size());
                    last = pixel;
                    hasLast = true;
                    if (places.size() > MAX_PALETTE) {
                        return null;
                    }
                }
            }
        }
        int depth = places.size() <= 2 ? 1 : places.size() <= 4 ? 2 : places.size() <= 16 ? 4 : 8;
        ByteArrayOutputStream colours = new ByteArrayOutputStream();
        ByteArrayOutputStream alphas = new ByteArrayOutputStream();
        for (int colour : places.keySet()) {
            colours.write(colour >> 16);
            colours.write(colour >> 8);
            colours.write(colour);
            if (colour >>> 24 != 0xFF) {
                alphas.write(colour >>> 24);
            }
        }
        int stride = 1 + (width * depth + 7) / 8;
        byte[] rows = new byte[stride * height];
        int last = pixels[0];
        int place = places.get(last);
        for (int i = 0; i < pixels.length; i++) {
            if (pixels[i] != last) {
                last = pixels[i];
                place = places.get(last);
            }
            int bit = i % width * depth;
            rows[i / width * stride + 1 + bit / 8] |= (byte) (place << (8 - depth - bit % 8));
        }
        return file(width, height, depth, TYPE_PALETTE, colours.toByteArray(),
                alphas.toByteArray(), deflate(rows));
    }

    /** Every pixel in full, with the row filter that gives the shortest file. */
    private static byte[] withColours(int[] pixels, int width, int height) throws IOException {
        boolean isSolid = true;
        for (int pixel : pixels) {
            isSolid &= pixel >>> 24 == 0xFF;
        }
        int bytes = isSolid ? 3 : 4;
        int stride = width * bytes;
        byte[] plain = new byte[stride * height];
        for (int i = 0; i < pixels.length; i++) {
            plain[i * bytes] = (byte) (pixels[i] >> 16);
            plain[i * bytes + 1] = (byte) (pixels[i] >> 8);
            plain[i * bytes + 2] = (byte) pixels[i];
            if (!isSolid) {
                plain[i * bytes + 3] = (byte) (pixels[i] >>> 24);
            }
        }
        byte[][] filtered = new byte[FILTERS + 1][(stride + 1) * height];
        for (int y = 0; y < height; y++) {
            int start = y * (stride + 1);
            int bestFilter = 0;
            long bestSum = Long.MAX_VALUE;
            for (int filter = 0; filter < FILTERS; filter++) {
                byte[] out = filtered[filter];
                out[start] = (byte) filter;
                long sum = 0;
                for (int x = 0; x < stride; x++) {
                    int value = plain[y * stride + x] - guess(plain, filter, x, y, stride, bytes);
                    out[start + 1 + x] = (byte) value;
                    sum += Math.abs((byte) value);
                }
                if (sum < bestSum) {
                    bestSum = sum;
                    bestFilter = filter;
                }
            }
            // The last form takes the filter with the smallest numbers in each row.
            System.arraycopy(filtered[bestFilter], start, filtered[FILTERS], start, stride + 1);
        }
        byte[] best = null;
        for (byte[] rows : filtered) {
            byte[] data = deflate(rows);
            best = best == null ? data : shorter(best, data);
        }
        return file(width, height, 8, isSolid ? TYPE_RGB : TYPE_RGBA, null, null, best);
    }

    /** The value that a PNG row filter expects at a place, from the bytes before it. */
    private static int guess(byte[] plain, int filter, int x, int y, int stride, int bytes) {
        int at = y * stride + x;
        int left = x >= bytes ? plain[at - bytes] & 0xFF : 0;
        int up = y > 0 ? plain[at - stride] & 0xFF : 0;
        int corner = x >= bytes && y > 0 ? plain[at - stride - bytes] & 0xFF : 0;
        return switch (filter) {
            case 0 -> 0;
            case 1 -> left;
            case 2 -> up;
            case 3 -> (left + up) / 2;
            case 4 -> {
                int toLeft = Math.abs(up - corner);
                int toUp = Math.abs(left - corner);
                int toCorner = Math.abs(left + up - 2 * corner);
                yield toLeft <= toUp && toLeft <= toCorner ? left : toUp <= toCorner ? up : corner;
            }
            default -> throw new IllegalArgumentException("No PNG filter " + filter);
        };
    }

    private static int[] pixelsOf(byte[] rows, int width, int height) {
        int stride = width * 4;
        byte[] plain = new byte[stride * height];
        for (int y = 0; y < height; y++) {
            int start = y * (stride + 1);
            for (int x = 0; x < stride; x++) {
                plain[y * stride + x] =
                        (byte) (rows[start + 1 + x] + guess(plain, rows[start], x, y, stride, 4));
            }
        }
        int[] pixels = new int[width * height];
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = Integer.rotateRight(ByteBuffer.wrap(plain, i * 4, 4).getInt(), 8);
        }
        return pixels;
    }

    /** Some of the artist's files have stray bytes after the end part, which no reader looks at. */
    private static byte[] upToItsEnd(byte[] file) {
        int at = SIGNATURE.length;
        while (!isPart(file, at, "IEND")) {
            at += 12 + lengthAt(file, at);
        }
        return Arrays.copyOf(file, at + 12);
    }

    private static byte[] dataOf(byte[] png) {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        for (int at = SIGNATURE.length; at < png.length; at += 12 + lengthAt(png, at)) {
            if (isData(png, at)) {
                data.write(png, at + 8, lengthAt(png, at));
            }
        }
        return data.toByteArray();
    }

    /** The same file with its rows packed again, and every other part as it is. */
    private static byte[] withData(byte[] png, byte[] rows) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.write(SIGNATURE);
        boolean isWritten = false;
        for (int at = SIGNATURE.length; at < png.length; at += 12 + lengthAt(png, at)) {
            if (!isData(png, at)) {
                out.write(png, at, 12 + lengthAt(png, at));
            } else if (!isWritten) {
                chunk(out, "IDAT", deflate(rows));
                isWritten = true;
            }
        }
        return bytes.toByteArray();
    }

    private static int lengthAt(byte[] png, int at) {
        return ByteBuffer.wrap(png, at, 4).getInt();
    }

    private static boolean isData(byte[] png, int at) {
        return isPart(png, at, "IDAT");
    }

    private static boolean isPart(byte[] png, int at, String type) {
        return new String(png, at + 4, 4, StandardCharsets.US_ASCII).equals(type);
    }

    private static byte[] file(int width, int height, int depth, int type, byte[] colours,
            byte[] alphas, byte[] data) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.write(SIGNATURE);
        chunk(out, "IHDR", ByteBuffer.allocate(13).putInt(width).putInt(height)
                .put((byte) depth).put((byte) type).array());
        if (colours != null) {
            chunk(out, "PLTE", colours);
        }
        if (alphas != null && alphas.length > 0) {
            chunk(out, "tRNS", alphas);
        }
        chunk(out, "IDAT", data);
        chunk(out, "IEND", new byte[0]);
        return bytes.toByteArray();
    }

    private static void chunk(DataOutputStream out, String type, byte[] content)
            throws IOException {
        byte[] name = type.getBytes(StandardCharsets.US_ASCII);
        CRC32 sum = new CRC32();
        sum.update(name);
        sum.update(content);
        out.writeInt(content.length);
        out.write(name);
        out.write(content);
        out.writeInt((int) sum.getValue());
    }

    private static byte[] inflate(byte[] data, String name) throws IOException {
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(data);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[1 << 16];
            while (!inflater.finished()) {
                int count = inflater.inflate(buffer);
                if (count == 0 && !inflater.finished()) {
                    throw new IOException("The picture data ends too early: " + name);
                }
                out.write(buffer, 0, count);
            }
            return out.toByteArray();
        } catch (DataFormatException exception) {
            throw new IOException("Broken picture data: " + name, exception);
        } finally {
            inflater.end();
        }
    }

    private static byte[] deflate(byte[] rows) {
        return SmallJar.deflate(rows, false);
    }
}
