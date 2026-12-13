package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.machine.MachineSounds;
import net.dumbcode.projectnublar.sequencer.SequencerSounds;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

final class SequencerSoundFilesTest {
    private static final Path SOUNDS =
            RepositoryFiles.resolve(
                    Path.of("common/src/main/resources/assets/projectnublar/sounds.json"));
    private static final Path LANG =
            RepositoryFiles.resolve(
                    Path.of("common/src/generated/resources/assets/projectnublar/lang/en_us.json"));
    private static final Path SOUND_FOLDER =
            RepositoryFiles.resolve(
                    Path.of("common/src/main/resources/assets/projectnublar/sounds"));

    /** The Sequencer events of L7 and D567. */
    private static final List<Identifier> EVENTS =
            List.of(
                    SequencerSounds.START_ID,
                    SequencerSounds.WORKING_ID,
                    SequencerSounds.FINISHED_ID,
                    SequencerSounds.SYNTHESIS_FINISHED_ID,
                    SequencerSounds.POWER_DOWN_ID,
                    SequencerSounds.DOOR_OPEN_ID,
                    SequencerSounds.DOOR_CLOSE_ID);

    /** The work sounds with their file names. */
    private static final Map<Identifier, String> FILES =
            Map.of(
                    SequencerSounds.WORKING_ID, "projectnublar:block/sequencer/working",
                    SequencerSounds.POWER_DOWN_ID, "projectnublar:block/sequencer/power_down",
                    SequencerSounds.START_ID, "projectnublar:block/sequencer/start",
                    SequencerSounds.FINISHED_ID, "projectnublar:block/sequencer/finished",
                    SequencerSounds.SYNTHESIS_FINISHED_ID,
                            "projectnublar:block/sequencer/synthesis_finished");

    /** The bytes at the start of an Ogg page. */
    private static final byte[] OGG_CAPTURE = "OggS".getBytes(StandardCharsets.US_ASCII);

    /** The offset of the segment count in an Ogg page header. */
    private static final int OGG_SEGMENT_COUNT_OFFSET = 26;

    /** The offset of the segment table, the first byte after the fixed Ogg page header. */
    private static final int OGG_SEGMENT_TABLE_OFFSET = 27;

    /** The packet type and the word that open the Vorbis identification header. */
    private static final byte[] VORBIS_ID_HEADER = {1, 'v', 'o', 'r', 'b', 'i', 's'};

    /** The bytes between the header word and the channel count: the Vorbis version. */
    private static final int VORBIS_VERSION_BYTES = 4;

    /** The working loop in the mod, a byte copy of the artist's file. */
    private static final Path WORKING_FILE = SOUND_FOLDER.resolve("block/sequencer/working.ogg");

    /**
     * The artist's loop file ({@code REPO/machines/sequencer/sounds}), where the controller puts it
     * for the build. It is not in git, so a checkout without it checks the hash only.
     */
    private static final Path WORKING_SOURCE =
            RepositoryFiles.resolve(Path.of("build/art/f1.4-sounds/computersound_06.ogg"));

    /** The SHA-256 of the artist's {@code computersound_06.ogg}, in lowercase hex. */
    private static final String WORKING_SOURCE_SHA256 =
            "6942338a2d4263ce8b764ddd2ead045454816220bca72a64c38d902c4d4155d7";

    /** SHA-256 of the lead's start sound, lib-09.ogg (D566). */
    private static final String START_SHA256 =
            "d9f808a49aa9ff793df3a440979fb7c40a287d8223b9c61fa1b55aeb0bafe81b";

    /** SHA-256 of the lead's sequencing-complete sound, lib-12.ogg (D567). */
    private static final String FINISHED_SHA256 =
            "f9e505a4c004efe0b55d4c6862c2195335c267f6f7b46c6521d26a8fc16fb08b";

    /** SHA-256 of the lead's synthesis-complete sound, lib-14.ogg (D567). */
    private static final String SYNTHESIS_FINISHED_SHA256 =
            "e7b34fe808b683e16f330cc84870620883a191039e822480fb0338515ee8993b";

    @Test
    void theEventIdsAreThePlannedOnes() {
        assertEquals(
                List.of(
                        "projectnublar:block.sequencer.start",
                        "projectnublar:block.sequencer.working",
                        "projectnublar:block.sequencer.finished",
                        "projectnublar:block.sequencer.synthesis_finished",
                        "projectnublar:block.sequencer.power_down",
                        "projectnublar:block.sequencer.door_open",
                        "projectnublar:block.sequencer.door_close"),
                EVENTS.stream().map(Identifier::toString).toList());
    }

    @Test
    void theDefinitionPlaysTheFourWorkSounds() {
        MachineSounds sounds = SequencerMachine.DEFINITION.sounds();
        assertSame(SequencerMachine.START_SOUND, sounds.start());
        assertSame(SequencerMachine.WORKING_SOUND, sounds.loop());
        assertSame(SequencerMachine.FINISHED_SOUND, sounds.finished());
        assertSame(SequencerMachine.POWER_DOWN_SOUND, sounds.powerDown());
    }

    @Test
    void soundsJsonHasEachEventAsABlockSoundWithItsSubtitle() throws IOException {
        JsonObject sounds = read(SOUNDS);
        for (Identifier event : EVENTS) {
            JsonObject entry = sounds.getAsJsonObject(event.getPath());
            assertNotNull(entry, "no sounds.json entry for " + event);
            assertEquals("block", entry.get("category").getAsString(), event.toString());
            assertEquals(
                    SequencerSounds.subtitleKey(event),
                    entry.get("subtitle").getAsString(),
                    event.toString());
        }
    }

    @Test
    void theStartAndTheFinishedSoundHaveAFile() throws IOException {
        JsonObject sounds = read(SOUNDS);
        assertSoundFile(sounds, SequencerSounds.START_ID);
        assertSoundFile(sounds, SequencerSounds.FINISHED_ID);
        assertSoundFile(sounds, SequencerSounds.SYNTHESIS_FINISHED_ID);
    }

    @Test
    void theLoopAndPowerDownHaveFilesAndBothDoorEventsStaySilent() throws IOException {
        JsonObject sounds = read(SOUNDS);
        assertSoundFile(sounds, SequencerSounds.WORKING_ID);
        assertSoundFile(sounds, SequencerSounds.POWER_DOWN_ID);
        for (Identifier door :
                List.of(SequencerSounds.DOOR_OPEN_ID, SequencerSounds.DOOR_CLOSE_ID)) {
            assertTrue(
                    sounds.getAsJsonObject(door.getPath()).getAsJsonArray("sounds").isEmpty(),
                    door + " has a file before the lead picked one");
        }
    }

    private static void assertSoundFile(JsonObject sounds, Identifier event) {
        JsonArray files = sounds.getAsJsonObject(event.getPath()).getAsJsonArray("sounds");
        assertEquals(1, files.size(), event.toString());
        JsonElement file = files.get(0);
        String name =
                file.isJsonObject()
                        ? file.getAsJsonObject().get("name").getAsString()
                        : file.getAsString();
        assertEquals(FILES.get(event), name, event.toString());
        assertFalse(
                file.isJsonObject() && file.getAsJsonObject().has("stream"),
                event + " should omit the stream flag");
    }

    @Test
    void eachSubtitleHasEnglishText() throws IOException {
        JsonObject lang = read(LANG);
        for (Identifier event : EVENTS) {
            String key = SequencerSounds.subtitleKey(event);
            assertTrue(lang.has(key), "no English text for " + key);
        }
    }

    @Test
    void theFourFilesExistAndAreMono() throws IOException {
        for (String name : FILES.values()) {
            String path = name.substring(name.indexOf(':') + 1) + ".ogg";
            Path file = SOUND_FOLDER.resolve(path);
            assertTrue(Files.isRegularFile(file), "no file " + file);
            assertEquals(1, vorbisChannels(Files.readAllBytes(file)), file + " is not mono");
        }
    }

    @Test
    void theStartSourceCopyInTheModIsTheNamedOne() throws IOException {
        assertPickedFile("start.ogg", START_SHA256);
    }

    @Test
    void theJobCompletionFilesAreTheLeadsPicks() throws IOException {
        assertPickedFile("finished.ogg", FINISHED_SHA256);
        assertPickedFile("synthesis_finished.ogg", SYNTHESIS_FINISHED_SHA256);
    }

    private static void assertPickedFile(String name, String expectedHash) throws IOException {
        Path file = SOUND_FOLDER.resolve("block/sequencer").resolve(name);
        assertEquals(expectedHash, sha256(Files.readAllBytes(file)), name);
    }

    @Test
    void theWorkingLoopIsTheArtistsFileUnchanged() throws IOException {
        byte[] working = Files.readAllBytes(WORKING_FILE);
        assertEquals(WORKING_SOURCE_SHA256, sha256(working), "SHA-256 of " + WORKING_FILE);
        if (Files.isRegularFile(WORKING_SOURCE)) {
            assertArrayEquals(
                    Files.readAllBytes(WORKING_SOURCE),
                    working,
                    WORKING_FILE + " is not a byte copy of " + WORKING_SOURCE);
        }
    }

    /** Returns the SHA-256 of the bytes in lowercase hex. */
    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            // Every Java platform must support SHA-256 (MessageDigest Javadoc).
            throw new IllegalStateException("no SHA-256 on this Java platform", e);
        }
    }

    /**
     * Returns the channel count of an Ogg Vorbis file: the byte after the Vorbis version in the
     * identification header, the first packet of the first page.
     */
    private static int vorbisChannels(byte[] ogg) {
        assertTrue(
                Arrays.equals(ogg, 0, OGG_CAPTURE.length, OGG_CAPTURE, 0, OGG_CAPTURE.length),
                "not an Ogg file");
        int packet = OGG_SEGMENT_TABLE_OFFSET + Byte.toUnsignedInt(ogg[OGG_SEGMENT_COUNT_OFFSET]);
        assertTrue(
                Arrays.equals(
                        ogg,
                        packet,
                        packet + VORBIS_ID_HEADER.length,
                        VORBIS_ID_HEADER,
                        0,
                        VORBIS_ID_HEADER.length),
                "the first packet is not a Vorbis identification header");
        return Byte.toUnsignedInt(ogg[packet + VORBIS_ID_HEADER.length + VORBIS_VERSION_BYTES]);
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }
}
