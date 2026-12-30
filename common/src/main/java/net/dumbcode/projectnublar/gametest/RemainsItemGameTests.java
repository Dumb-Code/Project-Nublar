package net.dumbcode.projectnublar.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.SpeciesPieces;
import net.dumbcode.projectnublar.data.FossilSetReloadListener;
import net.dumbcode.projectnublar.item.RemainsItem;
import net.dumbcode.projectnublar.item.RemainsRoll;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** The fresh bone item: its name, its sample, its model and its creative tab. */
public final class RemainsItemGameTests {
    private static final String ASSETS = "/assets/" + Constants.MODID + "/";

    private RemainsItemGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks the name, its English text and the sample of a fresh Tyrannosaurus skull. */
    public static void aFreshBoneOfATyrannosaurusSkullHasItsNameAndTheSourceRemains(
            GameTestHelper helper) {
        ItemStack stack = freshRexSkull();
        var name =
                Component.translatable(
                        "item.projectnublar.fresh_bone",
                        EntityInit.TYRANNOSAURUS_REX.get().getDescription(),
                        Component.translatable("piece.projectnublar.tyrannosaurus_skull"));
        helper.assertValueEqual(stack.getHoverName(), name, "fresh skull name");
        String english =
                readAsset("lang/en_us.json").get("item.projectnublar.fresh_bone").getAsString();
        helper.assertValueEqual(english, "Fresh %1$s %2$s", "English name");

        DNAData data = DNAData.fromStack(stack);
        helper.assertTrue(stack.is(ItemInit.FRESH_BONE.get()), "Wrong item: " + stack);
        helper.assertTrue(
                data.getEntityType() == EntityInit.TYRANNOSAURUS_REX.get(),
                "Wrong species: " + data.getEntityType());
        helper.assertValueEqual(
                data.getFossilPiece(), FossilPiece.TYRANNOSAURUS_SKULL, "fresh skull piece");
        helper.assertValueEqual(data.getSource(), DnaSource.REMAINS, "fresh skull source");
        helper.succeed();
    }

    /** Checks a made bone and every bone of a real roll with the loaded Tyrannosaurus set. */
    public static void aFreshBoneHasNoQuality(GameTestHelper helper) {
        helper.assertTrue(
                DNAData.fromStack(freshRexSkull()).getQuality() == null,
                "A fresh skull has a quality");
        List<ItemStack> remains =
                RemainsRoll.roll(
                        EntityInit.TYRANNOSAURUS_REX.getId(), 1, 0.75, RandomSource.create(0));
        helper.assertFalse(remains.isEmpty(), "A grown Tyrannosaurus left no bones");
        for (ItemStack bone : remains) {
            DNAData data = DNAData.fromStack(bone);
            helper.assertTrue(
                    bone.is(ItemInit.FRESH_BONE.get())
                            && bone.getCount() == 1
                            && data.getEntityType() == EntityInit.TYRANNOSAURUS_REX.get()
                            && data.getSource() == DnaSource.REMAINS
                            && data.getQuality() == null,
                    "Wrong rolled bone: " + bone);
        }
        helper.succeed();
    }

    /** Checks that each piece of the seven loaded sets draws the art of its best fossil. */
    public static void theFreshBoneModelHasACaseForEveryPieceOfEveryShippedSet(
            GameTestHelper helper) {
        JsonObject select = readAsset("items/fresh_bone.json").getAsJsonObject("model");
        helper.assertValueEqual(
                select.get("property").getAsString(),
                "projectnublar:fossil_texture",
                "fresh bone property");
        var models = new HashMap<String, String>();
        for (var element : select.getAsJsonArray("cases")) {
            JsonObject entry = element.getAsJsonObject();
            models.put(
                    entry.get("when").getAsString(),
                    entry.getAsJsonObject("model").get("model").getAsString());
        }

        for (Identifier species : SpeciesPieces.species()) {
            var set = FossilSetReloadListener.sets().get(species);
            helper.assertTrue(set != null, "No fossil set for " + species);
            for (var entry : set.pieces()) {
                helper.assertValueEqual(
                        models.get(entry.piece() + "_common"),
                        "projectnublar:item/fossil/" + entry.piece() + "_pristine",
                        "fresh bone model of " + entry.piece());
            }
        }
        helper.succeed();
    }

    /** Checks that the tab holds one fresh bone of each piece of each species. */
    public static void theFreshBoneIsInTheCreativeTab(GameTestHelper helper) {
        var stacks = AllVariantTubeGameTests.contents(helper, CreativeTabInit.MISC_TAB.get());
        long total = stacks.stream().filter(stack -> stack.is(ItemInit.FRESH_BONE.get())).count();
        helper.assertValueEqual(total, 48L, "fresh bones in the tab");
        for (Identifier species : SpeciesPieces.species()) {
            for (FossilPiece piece : SpeciesPieces.of(species)) {
                ItemStack bone = RemainsItem.freshBone(species, piece);
                helper.assertTrue(
                        stacks.stream().anyMatch(stack -> ItemStack.matches(stack, bone)),
                        "No fresh " + species + " " + piece + " in the tab");
            }
        }
        helper.succeed();
    }

    private static ItemStack freshRexSkull() {
        return RemainsItem.freshBone(
                EntityInit.TYRANNOSAURUS_REX.getId(), FossilPiece.TYRANNOSAURUS_SKULL);
    }

    private static JsonObject readAsset(String path) {
        try (var stream = RemainsItemGameTests.class.getResourceAsStream(ASSETS + path)) {
            if (stream == null) {
                throw new IllegalStateException("Missing asset " + path);
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read " + path, exception);
        }
    }
}
