package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.client.machine.MachineKeys;
import net.dumbcode.projectnublar.client.machine.MachineScreen;
import net.dumbcode.projectnublar.client.machine.StatusDisplay;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.gui.widget.TabBarWidget;
import net.dumbcode.projectnublar.machine.command.MachineCommand;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import org.junit.jupiter.api.Test;

/** Coverage of the machine framework's English translations in the shipped language file. */
class MachineLangKeysTest {
    private static final String EN_US = "/assets/projectnublar/lang/en_us.json";
    private static final List<String> FRAMEWORK_KEYS = List.of(
            MachineBlock.PART_FIRST_KEY,
            MachineBlock.TWO_PARTS_KEY,
            MachineBlock.THREE_PARTS_KEY,
            MachineCommand.TURBO_ON_KEY,
            MachineCommand.TURBO_OFF_KEY,
            MachineCommand.RIG_KEY,
            MachineCommand.RIG_NONE_KEY,
            MachineCommand.KIT_KEY,
            MachineCommand.UNKNOWN_KEY,
            MachineKeys.CATEGORY_NAME,
            MachineKeys.TOGGLE_STATUS_DISPLAY_NAME,
            StatusBarWidget.ENERGY_KEY,
            StatusBarWidget.RUNNING_KEY,
            StatusBarWidget.NOT_RUNNING_KEY,
            TabBarWidget.TOO_FAR_KEY,
            MachineScreen.WORKING_KEY,
            MachineBlockEntity.IDLE_KEY,
            MachineBlockEntity.UPGRADE_TIER_KEY,
            GeneratorBlockEntity.BURNING_KEY,
            GeneratorBlockEntity.ENERGY_KEY,
            StatusDisplay.TASK_KEY,
            StatusDisplay.TASK_FAILED_KEY,
            TestMachineBlockEntity.TASK_NAME_KEY,
            "block.projectnublar.basic_generator",
            "block.projectnublar.creative_generator",
            "block.projectnublar.gametest_machine",
            "block.projectnublar.gametest_machine_part",
            "item.projectnublar.gametest_machine_base",
            "item.projectnublar.gametest_machine_top",
            "item.projectnublar.gametest_machine_assembled",
            "item.projectnublar.gametest_machine_max_upgraded",
            "item.projectnublar.netherite_tank_upgrade",
            GeneratorBlockEntity.OVERLOAD_KEY,
            GeneratorBlockEntity.OFF_KEY,
            GeneratorBlockEntity.LOAD_KEY,
            GeneratorBlockEntity.FUEL_KEY);

    @Test
    void everyFrameworkKeyIsInEnUs() throws IOException {
        InputStream stream = MachineLangKeysTest.class.getResourceAsStream(EN_US);
        assertNotNull(stream, EN_US + " is missing from the test classpath");

        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            JsonObject language = JsonParser.parseReader(reader).getAsJsonObject();
            for (MachineIssue issue : MachineIssue.values()) {
                assertTranslated(language, issue.translationKey());
            }
            for (UpgradeKind kind : UpgradeKind.values()) {
                assertTranslated(language, kind.translationKey());
            }
            for (String key : FRAMEWORK_KEYS) {
                assertTranslated(language, key);
            }
        }
    }

    /** "Add the Nest first": each part of a build has a name without the machine's. */
    @Test
    void everyPartHasAShortName() throws IOException {
        InputStream stream = MachineLangKeysTest.class.getResourceAsStream(EN_US);
        assertNotNull(stream, EN_US + " is missing from the test classpath");
        Map<String, String> names = Map.ofEntries(
                Map.entry("processor_base", "Base"), Map.entry("processor_body", "Body"),
                Map.entry("processor_lid", "Lid"), Map.entry("processor_tanks", "Tanks"),
                Map.entry("sequencer_base", "Base"), Map.entry("sequencer_door", "Door"),
                Map.entry("sequencer_computer", "Computer"),
                Map.entry("sequencer_monitor", "Monitor"),
                Map.entry("egg_printer_base", "Base"), Map.entry("egg_printer_needle", "Needle"),
                Map.entry("egg_printer_platform", "Platform"),
                Map.entry("egg_printer_body", "Body"), Map.entry("incubator_base", "Base"),
                Map.entry("incubator_nest", "Nest"), Map.entry("incubator_lid", "Lid"),
                Map.entry("incubator_arm_base", "Arm Base"), Map.entry("incubator_arm", "Arm"),
                Map.entry("advanced_generator_chassis", "Chassis"),
                Map.entry("advanced_generator_housing", "Housing"),
                Map.entry("advanced_generator_power_rack", "Power Rack"),
                Map.entry("advanced_generator_breaker_unit", "Breaker Unit"),
                Map.entry("advanced_generator_control_console", "Control Console"));

        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            JsonObject language = JsonParser.parseReader(reader).getAsJsonObject();
            names.forEach((item, name) -> {
                String key = "item.projectnublar." + item + MachineBlock.SHORT_NAME_SUFFIX;
                assertTranslated(language, key);
                assertEquals(name, language.get(key).getAsString(), key);
            });
        }
    }

    /** The status panel above a working Processor names its task "Extracting DNA". */
    @Test
    void theProcessorTaskReadsExtractingDna() throws IOException {
        InputStream stream = MachineLangKeysTest.class.getResourceAsStream(EN_US);
        assertNotNull(stream, EN_US + " is missing from the test classpath");

        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            JsonObject language = JsonParser.parseReader(reader).getAsJsonObject();
            String key = "task.projectnublar.processor.extract";
            assertTranslated(language, key);
            assertEquals("Extracting DNA", language.get(key).getAsString());
        }
    }

    private static void assertTranslated(JsonObject language, String key) {
        assertTrue(language.has(key), () -> "Missing translation in " + EN_US + ": " + key);
    }
}
