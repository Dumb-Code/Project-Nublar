package net.dumbcode.projectnublar.event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.gametest.HerdGameTests;
import net.dumbcode.projectnublar.item.pouch.FossilPouchItem;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Checks the Post event seen by other NeoForge mods during real pouch pickups. */
@EventBusSubscriber(modid = Constants.MODID)
public final class FossilPickupGameTest {
    private static final Identifier ID = Constants.modLoc("pouchpickuppost");

    private FossilPickupGameTest() {
        throw new AssertionError("No instances");
    }

    /** Registers the NeoForge-only test function. */
    @SubscribeEvent
    public static void registerFunction(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, ID, () -> FossilPickupGameTest::pickupPost);
    }

    /** Runs the test in the fossil tests' arena. */
    @SubscribeEvent
    public static void registerTest(RegisterGameTestsEvent event) {
        var environment = event.registerEnvironment(ID);
        event.registerTest(ID, new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, ID),
                new TestData<>(environment, Constants.modLoc(HerdGameTests.ARENA), 100, 0, true)));
    }

    private static void pickupPost(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pouch = new ItemStack(ItemInit.FOSSIL_POUCH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, pouch);
        var amber = new ItemStack(ItemInit.AMBER_ITEM.get(), 3);
        checkPickup(helper, player, amber, 0);

        var slots = new ArrayList<>(Collections.nCopies(FossilPouchItem.SLOTS,
                amber.copyWithCount(64)));
        slots.set(0, amber.copyWithCount(63));
        var oneSpace = ItemContainerContents.fromItems(slots);
        pouch.set(DataComponents.CONTAINER, oneSpace);
        checkPickup(helper, player, amber, 0);

        pouch.set(DataComponents.CONTAINER, oneSpace);
        for (int i = 1; i < Inventory.INVENTORY_SIZE; i++) {
            player.getInventory().setItem(i, new ItemStack(Items.STICK, 64));
        }
        player.getInventory().setItem(1, amber.copyWithCount(63));
        checkPickup(helper, player, amber, 1);
        helper.succeed();
    }

    private static void checkPickup(GameTestHelper helper, Player player, ItemStack original,
                                    int remaining) {
        // Keep counts at dispatch time. Vanilla restores the discarded entity's count afterwards.
        record Pickup(ItemStack original, int remaining) {}
        var entity = new ItemEntity(helper.getLevel(), 0, 0, 0, original.copy());
        List<Pickup> events = new ArrayList<>();
        Consumer<ItemEntityPickupEvent.Post> listener = event -> {
            if (event.getPlayer() == player && event.getItemEntity() == entity) {
                events.add(new Pickup(event.getOriginalStack().copy(),
                        event.getCurrentStack().getCount()));
            }
        };
        NeoForge.EVENT_BUS.addListener(ItemEntityPickupEvent.Post.class, listener);
        try {
            entity.setNoPickUpDelay();
            entity.playerTouch(player);
            helper.assertTrue(events.size() == 1 && events.getFirst().remaining() == remaining
                            && ItemStack.matches(events.getFirst().original(), original),
                    "Expected one Post for three amber with " + remaining + " left: " + events);
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
        }
    }
}
