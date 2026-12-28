package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.loading.definition.geometry.Geometry;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.AdvancedGeneratorParts;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.client.incubator.IncubatorRenderer;
import net.dumbcode.projectnublar.client.printer.EggPrinterRenderer;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Reading;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The bones that a ghost draws: those that the click would add, on the real models. */
class PartGhostBonesTest {
    /** Hiding bones needs none of the client's model resolvers. */
    private static final BlockEntityRendererProvider.Context CONTEXT =
            new BlockEntityRendererProvider.Context(null, null, null, null, null, null, null, null);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    private static BakedGeoModel bake(String name) throws IOException {
        Path file =
                RepositoryFiles.resolve(
                        Path.of(
                                "common/src/main/resources/assets/projectnublar",
                                "geckolib/models/block/" + name + ".geo.json"));
        try (var reader = Files.newBufferedReader(file)) {
            return Geometry.GSON
                    .fromJson(JsonParser.parseReader(reader), Geometry.class)
                    .bake(Constants.modLoc("block/" + name));
        }
    }

    /** Returns the bones that a part adds to the parts that stand. */
    private static Set<String> added(
            MachineRenderer<?> renderer, MachineDefinition machine, int standing, int part)
            throws IOException {
        BakedGeoModel model = bake(machine.name());
        Set<String> added = new HashSet<>(shown(renderer, machine, model, standing | 1 << part));
        shown(renderer, machine, model, standing).forEach(added::remove);
        return added;
    }

    private static List<String> shown(
            MachineRenderer<?> renderer, MachineDefinition machine, BakedGeoModel model, int mask) {
        Set<String> hidden = MachineRenderer.hiddenBones(machine.parts(), mask);
        renderer.addHiddenBones(null, mask, hidden);
        return MachineRenderer.shownBones(model, hidden);
    }

    @Test
    void theNestAddsItsOwnBonesAndNotThoseOfTheBase() throws IOException {
        var renderer = new IncubatorRenderer(CONTEXT);
        int base = 1 << IncubatorMachine.BASE;
        assertEquals(
                Set.of("nest", "bedding"),
                added(renderer, IncubatorMachine.DEFINITION, base, IncubatorMachine.NEST));
    }

    /** The lid of the printer is no child of its Body, and it comes with the Body. */
    @Test
    void theBodyOfTheEggPrinterBringsItsLid() throws IOException {
        var renderer = new EggPrinterRenderer(CONTEXT);
        int base = 1 << EggPrinterMachine.BASE;
        assertEquals(
                Set.of("Body", "power_port", "Door"),
                added(renderer, EggPrinterMachine.DEFINITION, base, EggPrinterMachine.BODY));
        assertEquals(
                Set.of("Panel"),
                added(renderer, EggPrinterMachine.DEFINITION, base, EggPrinterMachine.PLATFORM));
    }

    /** The skirt of the Housing is a child of the Chassis, whose own faces must not come too. */
    @Test
    void theHousingDrawsUnderTheHiddenChassis() throws IOException {
        BakedGeoModel model = bake("advanced_generator");
        var pose = new AdvancedGeneratorRenderer(CONTEXT).newPose(model);
        int chassis = 1 << AdvancedGeneratorParts.CHASSIS;
        pose.update(new Reading(), 0, chassis | 1 << AdvancedGeneratorParts.HOUSING);
        pose.hideParts(chassis);
        Set<String> drawn = new HashSet<>();
        for (var snapshot : pose.snapshots) {
            if (!snapshot.isHidden()) {
                drawn.add(snapshot.getBone().name());
            }
        }
        assertEquals(
                Set.of(
                        "body",
                        "housing_skirt",
                        "power_port_left",
                        "power_port_right",
                        "roof_hatch",
                        "logo_roof"),
                drawn);
    }
}
