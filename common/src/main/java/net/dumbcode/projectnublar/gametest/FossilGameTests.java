package net.dumbcode.projectnublar.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import it.unimi.dsi.fastutil.objects.Object2IntArrayMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.DnaState;
import net.dumbcode.projectnublar.api.dinosaur.PigmentClass;
import net.dumbcode.projectnublar.api.fossil.AmberOrigin;
import net.dumbcode.projectnublar.api.fossil.Band;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.DepthBand;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.PigmentBiomes;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.api.fossil.QualitySpread;
import net.dumbcode.projectnublar.api.fossil.SpeciesPieces;
import net.dumbcode.projectnublar.api.loot.functions.AmberItemFunction;
import net.dumbcode.projectnublar.api.loot.functions.FossilItemFunction;
import net.dumbcode.projectnublar.block.AmberOreBlock;
import net.dumbcode.projectnublar.block.FossilBlock;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorInput;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.item.AmberItem;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.item.pouch.FossilPouchItem;
import net.dumbcode.projectnublar.menutypes.FossilPouchMenu;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.api.fossil.FossilSet;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.dumbcode.projectnublar.data.FossilSetReloadListener;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.registry.FeatureInit;
import net.dumbcode.projectnublar.worldgen.AirSeek;
import net.dumbcode.projectnublar.worldgen.FossilConfiguration;
import net.dumbcode.projectnublar.worldgen.FossilForm;
import net.dumbcode.projectnublar.worldgen.VeinBiomes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StaticCache2D;
import net.minecraft.util.context.ContextKeySet;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkPyramid;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Server tests for fossil data and placement. */
public final class FossilGameTests {
    /** The exposed-vein chance of a try that must stay where it was picked. */
    private static final double NO_EXPOSED_VEIN = 0.0;

    private FossilGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks item and screen insertion against the same fossil and amber filter. */
    public static void thePouchRefusesOtherItems(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pouch = new ItemStack(ItemInit.FOSSIL_POUCH.get());
        player.getInventory().setItem(0, pouch);
        var menu = new FossilPouchMenu(1, player.getInventory(), 0);
        var stick = new ItemStack(Items.STICK);
        var secondPouch = pouch.copy();
        helper.assertTrue(FossilPouchItem.insert(pouch, stick) == 0 && stick.getCount() == 1
                        && FossilPouchItem.insert(pouch, secondPouch) == 0
                        && secondPouch.getCount() == 1, "Pouch consumed a refused item");
        var slot = menu.getSlot(0);
        helper.assertTrue(!slot.mayPlace(stick) && !slot.mayPlace(secondPouch)
                        && slot.mayPlace(pouchSkulls(1, BiomeGroup.DESERT))
                        && slot.mayPlace(new ItemStack(ItemInit.AMBER_ITEM.get())),
                "Wrong pouch slot filter");
        player.getInventory().setItem(9, stick);
        helper.assertTrue(menu.quickMoveStack(player, 27).isEmpty(), "Shift-click moved a stick");
        menu.setCarried(pouchSkulls(2, BiomeGroup.DESERT));
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(FossilPouchItem.contents(pouch).getFirst().getCount() == 2
                        && menu.getCarried().isEmpty(), "Click did not save the fossils");
        menu.quickMoveStack(player, 0);
        helper.assertTrue(FossilPouchItem.contents(pouch).getFirst().isEmpty(),
                "Shift-click did not remove the fossils");
        // Vanilla moves outward from the last hotbar slot. Shift the same stack back.
        menu.clicked(menu.slots.size() - 1, 0, ContainerInput.QUICK_MOVE, player);
        helper.assertTrue(FossilPouchItem.contents(pouch).getFirst().getCount() == 2,
                "Shift-click did not return the fossils");
        menu.setCarried(new ItemStack(ItemInit.AMBER_ITEM.get(), 4));
        menu.clicked(FossilPouchMenu.SLOT_CLICKED_OUTSIDE, 0, ContainerInput.QUICK_CRAFT, player);
        menu.clicked(1, 1, ContainerInput.QUICK_CRAFT, player);
        menu.clicked(2, 1, ContainerInput.QUICK_CRAFT, player);
        menu.clicked(FossilPouchMenu.SLOT_CLICKED_OUTSIDE, 2, ContainerInput.QUICK_CRAFT, player);
        var slots = FossilPouchItem.contents(pouch);
        helper.assertTrue(menu.getCarried().isEmpty()
                        && slots.get(1).getCount() == 2 && slots.get(2).getCount() == 2,
                "Drag did not save the two amber stacks");
        helper.succeed();
    }

    /** Checks equal skulls merge only within their original biome group. */
    public static void fossilsOfTwoBiomeGroupsStayApart(GameTestHelper helper) {
        var pouch = new ItemStack(ItemInit.FOSSIL_POUCH.get());
        FossilPouchItem.insert(pouch, pouchSkulls(5, BiomeGroup.DESERT));
        FossilPouchItem.insert(pouch, pouchSkulls(5, BiomeGroup.BADLANDS));
        var slots = FossilPouchItem.contents(pouch);
        helper.assertTrue(ItemStack.matches(slots.get(0), pouchSkulls(5, BiomeGroup.DESERT))
                        && ItemStack.matches(slots.get(1), pouchSkulls(5, BiomeGroup.BADLANDS)),
                "Skulls from two groups should occupy two slots");
        FossilPouchItem.insert(pouch, pouchSkulls(5, BiomeGroup.DESERT));
        slots = FossilPouchItem.contents(pouch);
        helper.assertTrue(ItemStack.matches(slots.get(0), pouchSkulls(10, BiomeGroup.DESERT))
                        && ItemStack.matches(slots.get(1), pouchSkulls(5, BiomeGroup.BADLANDS)),
                "Only the desert stack should grow");
        helper.succeed();
    }

    /** Checks the copied vanilla container component preserves both stacks and their positions. */
    public static void thePouchKeepsItsContents(GameTestHelper helper) {
        var pouch = new ItemStack(ItemInit.FOSSIL_POUCH.get());
        var amber = new ItemStack(ItemInit.AMBER_ITEM.get(), 3);
        FossilPouchItem.insert(pouch, pouchSkulls(10, BiomeGroup.DESERT));
        FossilPouchItem.insert(pouch, amber.copy());
        var slots = FossilPouchItem.contents(pouch.copy());
        helper.assertTrue(slots.size() == 27
                        && ItemStack.matches(slots.getFirst(), pouchSkulls(10, BiomeGroup.DESERT))
                        && ItemStack.matches(slots.get(1), amber), "Copy lost pouch contents");
        slots.getFirst().shrink(1);
        helper.assertTrue(FossilPouchItem.contents(pouch).getFirst().getCount() == 10,
                "Contents exposed mutable component stacks");
        helper.succeed();
    }

    /** Counts the drops before fire or lava can damage them on the next tick. */
    public static void aDestroyedPouchWith3StacksDropsExactlyThese3StacksOnceAndNoPouch(
            GameTestHelper helper) {
        var sources = helper.getLevel().damageSources();
        checkDestroyedPouch(helper, sources.inFire());
        checkDestroyedPouch(helper, sources.lava());
        checkDestroyedPouch(helper, sources.explosion(null));
        helper.succeed();
    }

    private static void checkDestroyedPouch(GameTestHelper helper, DamageSource source) {
        var amber = new ItemStack(ItemInit.AMBER_ITEM.get(), 3);
        amber.set(DataComponentInit.AMBER_ORIGIN.get(),
                new AmberOrigin(DepthBand.JURASSIC, BiomeGroup.RIVER));
        var expected = List.of(pouchSkulls(2, BiomeGroup.DESERT), amber,
                pouchSkulls(5, BiomeGroup.BADLANDS));
        ItemEntity pouch = helper.spawnItem(ItemInit.FOSSIL_POUCH.get(), 1.5F, 1, 1.5F);
        for (ItemStack stack : expected) {
            FossilPouchItem.insert(pouch.getItem(), stack.copy());
        }
        helper.assertTrue(hasContents(pouch.getItem(), expected), "Failed to fill the pouch");

        pouch.hurtServer(helper.getLevel(), source, 5);
        helper.assertTrue(pouch.isRemoved() && hasContents(pouch.getItem(), List.of()),
                source + " did not destroy and empty the pouch");
        var drops = helper.getEntities(EntityTypes.ITEM);
        helper.assertTrue(drops.size() == 3, source + " dropped " + drops);
        for (ItemStack stack : expected) {
            helper.assertTrue(drops.stream().anyMatch(drop ->
                            drop.position().equals(pouch.position())
                                    && ItemStack.matches(drop.getItem(), stack)),
                    source + " did not drop " + stack + " at the pouch");
        }
        drops.forEach(Entity::discard);
    }

    /** Checks clicks on either endpoint of a swap cannot move the open pouch. */
    public static void theOpenPouchCannotMove(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        Inventory inventory = player.getInventory();
        var pouch = new ItemStack(ItemInit.FOSSIL_POUCH.get());
        FossilPouchItem.insert(pouch, pouchSkulls(5, BiomeGroup.DESERT));
        var before = pouch.copy();
        inventory.setItem(0, pouch);
        var menu = new FossilPouchMenu(1, inventory, 0);
        int hotbar = 27 + 27;
        menu.clicked(hotbar, 0, ContainerInput.PICKUP, player);
        menu.clicked(hotbar, 1, ContainerInput.SWAP, player);
        menu.clicked(0, 0, ContainerInput.SWAP, player);
        // A regular inventory slot accepts a pouch, so the swap source must also be locked.
        menu.clicked(27, 0, ContainerInput.SWAP, player);
        menu.clicked(hotbar, Inventory.SLOT_OFFHAND, ContainerInput.SWAP, player);
        menu.clicked(hotbar, 1, ContainerInput.THROW, player);
        helper.assertTrue(inventory.getItem(0) == pouch && menu.getCarried().isEmpty()
                        && ItemStack.matches(before, pouch), "Click moved or changed open pouch");
        inventory.setItem(0, pouch.copy());
        helper.assertTrue(!menu.stillValid(player), "Menu accepted a different identical pouch");
        inventory.setItem(0, ItemStack.EMPTY);
        inventory.setItem(Inventory.SLOT_OFFHAND, pouch);
        helper.assertTrue(!menu.stillValid(player), "Menu survived removal of the original pouch");
        var offhand = new FossilPouchMenu(2, inventory, Inventory.SLOT_OFFHAND);
        offhand.clicked(27, Inventory.SLOT_OFFHAND, ContainerInput.SWAP, player);
        helper.assertTrue(inventory.getItem(Inventory.SLOT_OFFHAND) == pouch
                        && ItemStack.matches(before, pouch), "Swap moved the open offhand pouch");
        helper.succeed();
    }

    /** Checks a left click moves all ten common skulls off the cursor. */
    public static void aFossilClickedOnThePouchGoesIn(GameTestHelper helper) {
        checkClickInserts(helper, pouchSkulls(10, BiomeGroup.DESERT));
    }

    /** Checks amber uses the same inventory click as fossils. */
    public static void amberClickedOnThePouchGoesIn(GameTestHelper helper) {
        checkClickInserts(helper, new ItemStack(ItemInit.AMBER_ITEM.get(), 3));
    }

    private static void checkClickInserts(GameTestHelper helper, ItemStack expected) {
        var player = playerWithPouch(helper);
        var menu = player.inventoryMenu;
        var slot = menu.getSlot(InventoryMenu.USE_ROW_SLOT_START);
        var pouch = slot.getItem();
        menu.setCarried(expected.copy());
        menu.clicked(InventoryMenu.USE_ROW_SLOT_START, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(slot.getItem() == pouch && menu.getCarried().isEmpty()
                        && hasContents(pouch, List.of(expected)),
                "Left click did not move the carried stack into the pouch");
        helper.succeed();
    }

    /** Checks a partial insert leaves six skulls on the cursor, even after a second click. */
    public static void whatDoesNotFitStaysOnTheCursor(GameTestHelper helper) {
        var player = playerWithPouch(helper);
        var menu = player.inventoryMenu;
        var slot = menu.getSlot(InventoryMenu.USE_ROW_SLOT_START);
        var pouch = slot.getItem();
        var full = pouchSkulls(64, BiomeGroup.DESERT);
        for (int i = 0; i < FossilPouchItem.SLOTS - 1; i++) {
            FossilPouchItem.insert(pouch, full.copy());
        }
        FossilPouchItem.insert(pouch, full.copyWithCount(60));
        menu.setCarried(full.copyWithCount(10));
        var expected = Collections.nCopies(FossilPouchItem.SLOTS, full);
        for (int click = 0; click < 2; click++) {
            menu.clicked(InventoryMenu.USE_ROW_SLOT_START, 0, ContainerInput.PICKUP, player);
            helper.assertTrue(slot.getItem() == pouch
                            && ItemStack.matches(full.copyWithCount(6), menu.getCarried())
                            && hasContents(pouch, expected),
                    "A partial or full pouch mishandled the remaining skulls");
        }
        helper.succeed();
    }

    /** Checks an unrelated item swaps with the pouch without changing its contents. */
    public static void anotherItemStaysOutOfThePouch(GameTestHelper helper) {
        checkVanillaSwap(helper, new ItemStack(Items.STICK), 0);
    }

    /** Checks a right click carrying skulls performs the ordinary inventory swap. */
    public static void aRightClickWithAFossilPutsNothingIn(GameTestHelper helper) {
        checkVanillaSwap(helper, pouchSkulls(10, BiomeGroup.DESERT), 1);
    }

    private static void checkVanillaSwap(GameTestHelper helper, ItemStack carried, int button) {
        var player = playerWithPouch(helper, new ItemStack(ItemInit.AMBER_ITEM.get(), 3));
        var menu = player.inventoryMenu;
        var slot = menu.getSlot(InventoryMenu.USE_ROW_SLOT_START);
        var before = slot.getItem().copy();
        menu.setCarried(carried.copy());
        menu.clicked(InventoryMenu.USE_ROW_SLOT_START, button, ContainerInput.PICKUP, player);
        helper.assertTrue(ItemStack.matches(before, menu.getCarried())
                        && ItemStack.matches(carried, slot.getItem()),
                "Expected the unchanged pouch and carried item to swap");
        helper.succeed();
    }

    /** Checks successive right clicks remove whole stacks in descending slot order. */
    public static void aRightClickTakesOneStackOut(GameTestHelper helper) {
        var skulls = pouchSkulls(10, BiomeGroup.DESERT);
        var amber = new ItemStack(ItemInit.AMBER_ITEM.get(), 3);
        var player = playerWithPouch(helper, skulls, amber);
        var menu = player.inventoryMenu;
        var slot = menu.getSlot(InventoryMenu.USE_ROW_SLOT_START);
        var pouch = slot.getItem();
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(InventoryMenu.USE_ROW_SLOT_START, 1, ContainerInput.PICKUP, player);
        helper.assertTrue(ItemStack.matches(amber, menu.getCarried()) && slot.getItem() == pouch
                        && hasContents(pouch, List.of(skulls)),
                "Expected three amber on the cursor and only the skulls in the pouch");
        player.getInventory().setItem(1, menu.getCarried());
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(InventoryMenu.USE_ROW_SLOT_START, 1, ContainerInput.PICKUP, player);
        helper.assertTrue(ItemStack.matches(skulls, menu.getCarried()) && slot.getItem() == pouch
                        && hasContents(pouch, List.of()),
                "Expected ten skulls on the cursor and an empty pouch");
        helper.succeed();
    }

    /** Checks an empty pouch consumes the right click and stays in its slot. */
    public static void aRightClickOnAnEmptyPouchMovesNothing(GameTestHelper helper) {
        var player = playerWithPouch(helper);
        var menu = player.inventoryMenu;
        var slot = menu.getSlot(InventoryMenu.USE_ROW_SLOT_START);
        var pouch = slot.getItem();
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(InventoryMenu.USE_ROW_SLOT_START, 1, ContainerInput.PICKUP, player);
        helper.assertTrue(menu.getCarried().isEmpty() && slot.getItem() == pouch,
                "Right click picked up the empty pouch");
        helper.succeed();
    }

    /** Checks taking a stack out and clicking it back restores the complete pouch. */
    public static void takeOutAndInsertLoseNothing(GameTestHelper helper) {
        var skulls = pouchSkulls(10, BiomeGroup.DESERT);
        var player = playerWithPouch(helper, new ItemStack(ItemInit.AMBER_ITEM.get(), 3), skulls);
        var menu = player.inventoryMenu;
        var slot = menu.getSlot(InventoryMenu.USE_ROW_SLOT_START);
        var before = slot.getItem().copy();
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(InventoryMenu.USE_ROW_SLOT_START, 1, ContainerInput.PICKUP, player);
        helper.assertTrue(ItemStack.matches(skulls, menu.getCarried()), "Skulls never came out");
        menu.clicked(InventoryMenu.USE_ROW_SLOT_START, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(ItemStack.matches(before, slot.getItem()) && menu.getCarried().isEmpty(),
                "Returning the skulls changed the contents or left skulls on the cursor");
        helper.succeed();
    }

    /** Checks both bundle-style clicks leave the open pouch and cursor intact. */
    public static void theOpenPouchTakesNoClick(GameTestHelper helper) {
        var player = playerWithPouch(helper, new ItemStack(ItemInit.AMBER_ITEM.get(), 3));
        var inventory = player.getInventory();
        var pouch = inventory.getItem(0);
        var before = pouch.copy();
        var menu = new FossilPouchMenu(1, inventory, 0);
        player.containerMenu = menu;
        int lockedSlot = menu.findSlot(inventory, 0).orElseThrow();
        var skulls = pouchSkulls(10, BiomeGroup.DESERT);
        menu.setCarried(skulls.copy());
        menu.clicked(lockedSlot, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(inventory.getItem(0) == pouch && ItemStack.matches(before, pouch)
                        && ItemStack.matches(skulls, menu.getCarried()),
                "Left click changed the open pouch or the carried skulls");
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(lockedSlot, 1, ContainerInput.PICKUP, player);
        helper.assertTrue(inventory.getItem(0) == pouch && ItemStack.matches(before, pouch)
                        && menu.getCarried().isEmpty(), "Right click took amber from open pouch");
        helper.succeed();
    }

    /** Checks both pouch clicks in an unmodifiable slot outside the pouch menu. */
    public static void anUnmodifiableSlotConsumesBothPouchClicks(GameTestHelper helper) {
        var player = playerWithPouch(helper, new ItemStack(ItemInit.AMBER_ITEM.get(), 3));
        var slot = new Slot(player.getInventory(), 0, 0, 0) {
            @Override
            public boolean mayPickup(Player owner) {
                return false;
            }
        };
        var pouch = slot.getItem();
        var before = pouch.copy();
        var menu = player.inventoryMenu;
        var cursor = SlotAccess.of(menu::getCarried, menu::setCarried);
        var skulls = pouchSkulls(2, BiomeGroup.DESERT);
        cursor.set(skulls.copy());
        helper.assertTrue(pouch.getItem().overrideOtherStackedOnMe(pouch, cursor.get(), slot,
                        ClickAction.PRIMARY, player, cursor)
                        && ItemStack.matches(cursor.get(), skulls)
                        && slot.getItem() == pouch && ItemStack.matches(pouch, before),
                "A protected slot must consume insertion and keep both stacks");
        cursor.set(ItemStack.EMPTY);
        helper.assertTrue(pouch.getItem().overrideOtherStackedOnMe(pouch, cursor.get(), slot,
                        ClickAction.SECONDARY, player, cursor) && cursor.get().isEmpty()
                        && slot.getItem() == pouch && ItemStack.matches(pouch, before),
                "A protected slot must consume extraction and keep both stacks");
        helper.succeed();
    }

    /** Checks forty individual pickups merge by fossil data in a non-hotbar pouch. */
    public static void thePouchCollectsPickedUpFossils(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pouch = new ItemStack(ItemInit.FOSSIL_POUCH.get());
        player.getInventory().setItem(20, pouch);
        var skulls = pouchSkulls(25, BiomeGroup.DESERT);
        var necks = FossilItem.create(EntityInit.VELOCIRAPTOR.getId(), FossilPiece.NECK,
                Quality.PRISTINE, BiomeGroup.DESERT).copyWithCount(15);
        for (var stack : List.of(skulls, necks)) {
            for (int i = 0; i < stack.getCount(); i++) {
                var entity = pickupEntity(player, stack.copyWithCount(1));
                entity.playerTouch(player);
                helper.assertTrue(entity.isRemoved(), "Collected fossil remained on the ground");
            }
        }
        helper.assertTrue(hasContents(pouch, List.of(skulls, necks))
                        && player.getInventory().countItem(ItemInit.FOSSIL_ITEM.get()) == 0,
                "Expected 25 skulls and 15 necks in the pouch and no loose fossils");
        helper.succeed();
    }

    /** Checks both the pickup delay and the designated recipient before collection. */
    public static void aPickupDelayIsRespected(GameTestHelper helper) {
        var player = playerWithPouch(helper);
        var fossil = pouchSkulls(1, BiomeGroup.DESERT);
        var entity = pickupEntity(player, fossil.copy());
        entity.setPickUpDelay(40);
        entity.playerTouch(player);
        helper.assertTrue(!entity.isRemoved() && ItemStack.matches(entity.getItem(), fossil),
                "Collected a fossil during its pickup delay");
        entity.setPickUpDelay(-1);
        entity.playerTouch(player);
        helper.assertTrue(!entity.isRemoved() && ItemStack.matches(entity.getItem(), fossil)
                        && hasContents(player.getMainHandItem(), List.of())
                        && player.getInventory().countItem(fossil.getItem()) == 0,
                "Collected a fossil with pickup delay -1");
        entity.setNoPickUpDelay();
        entity.setTarget(helper.makeMockPlayer(GameType.SURVIVAL).getUUID());
        entity.playerTouch(player);
        helper.assertTrue(!entity.isRemoved() && ItemStack.matches(entity.getItem(), fossil)
                        && hasContents(player.getMainHandItem(), List.of())
                        && player.getInventory().countItem(fossil.getItem()) == 0,
                "Collected a fossil reserved for another player");
        helper.succeed();
    }

    /** Checks an ordinary pickup reaches the player's inventory with an empty pouch. */
    public static void otherItemsGoToTheInventory(GameTestHelper helper) {
        var player = playerWithPouch(helper);
        var entity = pickupEntity(player, new ItemStack(Items.STICK));
        entity.playerTouch(player);
        helper.assertTrue(entity.isRemoved() && player.getInventory().countItem(Items.STICK) == 1
                        && hasContents(player.getMainHandItem(), List.of()),
                "A pouch interfered with a stick pickup");
        helper.succeed();
    }

    /** Checks a full pouch passes a fossil to the normal inventory. */
    public static void aFullPouchSendsTheRestToTheInventory(GameTestHelper helper) {
        var full = pouchSkulls(64, BiomeGroup.DESERT);
        var level = helper.getLevel();
        var player = new ServerPlayer(level.getServer(), level,
                new GameProfile(UUID.randomUUID(), "pickup-test"),
                ClientInformation.createDefault()) {
            private int takePackets;
            private int lastTakeAmount;

            @Override
            public GameType gameMode() {
                return GameType.SURVIVAL;
            }

            @Override
            public void take(Entity entity, int amount) {
                takePackets++;
                lastTakeAmount = amount;
                super.take(entity, amount);
            }
        };
        GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
        var pouch = new ItemStack(ItemInit.FOSSIL_POUCH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, pouch);
        for (int i = 0; i < FossilPouchItem.SLOTS; i++) {
            FossilPouchItem.insert(pouch, full.copy());
        }
        var entity = pickupEntity(player, full.copyWithCount(1));
        entity.playerTouch(player);
        helper.assertTrue(entity.isRemoved() && player.getInventory().countItem(full.getItem()) == 1
                        && hasContents(pouch, Collections.nCopies(FossilPouchItem.SLOTS, full)),
                "Expected one loose fossil beside the full pouch");

        var amber = new ItemStack(ItemInit.AMBER_ITEM.get(), 3);
        var slots = new ArrayList<>(Collections.nCopies(FossilPouchItem.SLOTS, full));
        slots.set(FossilPouchItem.SLOTS - 1, amber.copyWithCount(63));
        pouch.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
        var spare = new ItemStack(ItemInit.FOSSIL_POUCH.get());
        player.getInventory().setItem(Inventory.SLOT_OFFHAND, spare);
        var split = pickupEntity(player, amber.copy());
        split.playerTouch(player);
        slots.set(FossilPouchItem.SLOTS - 1, amber.copyWithCount(64));
        helper.assertTrue(split.isRemoved() && hasContents(pouch, slots)
                        && hasContents(spare, List.of(amber.copyWithCount(2)))
                        && player.getInventory().countItem(amber.getItem()) == 0,
                "Expected the first pouch to take one amber and the offhand pouch to take two");

        player.getInventory().setItem(Inventory.SLOT_OFFHAND, ItemStack.EMPTY);
        slots.set(FossilPouchItem.SLOTS - 1, amber.copyWithCount(63));
        pouch.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
        split = pickupEntity(player, amber.copy());
        int beforeSplit = player.takePackets;
        split.playerTouch(player);
        helper.assertTrue(player.takePackets - beforeSplit == 1,
                "Split pickup sent " + (player.takePackets - beforeSplit) + " take packets");
        slots.set(FossilPouchItem.SLOTS - 1, amber.copyWithCount(64));
        helper.assertTrue(split.isRemoved() && hasContents(pouch, slots)
                        && player.getInventory().countItem(amber.getItem()) == 2,
                "Expected the two remaining amber in normal inventory");
        for (int slot = 1; slot < Inventory.INVENTORY_SIZE; slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.STICK, 64));
        }
        slots.set(FossilPouchItem.SLOTS - 1, amber.copyWithCount(63));
        pouch.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
        split = pickupEntity(player, amber.copy());
        split.playerTouch(player);
        slots.set(FossilPouchItem.SLOTS - 1, amber.copyWithCount(64));
        helper.assertTrue(!split.isRemoved() && ItemStack.matches(split.getItem(),
                        amber.copyWithCount(2)) && hasContents(pouch, slots),
                "Expected two amber to remain on the ground with a full inventory");
        slots.set(FossilPouchItem.SLOTS - 1, amber.copyWithCount(63));
        pouch.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(slots));
        player.getInventory().setItem(1, amber.copyWithCount(63));
        int before = player.getStats().getValue(Stats.ITEM_PICKED_UP, amber.getItem());
        split = pickupEntity(player, amber.copy());
        beforeSplit = player.takePackets;
        split.playerTouch(player);
        helper.assertTrue(player.takePackets - beforeSplit == 1 && player.lastTakeAmount == 2,
                "Expected one take packet for two amber, got " + (player.takePackets - beforeSplit)
                        + " packets with last amount " + player.lastTakeAmount);
        slots.set(FossilPouchItem.SLOTS - 1, amber.copyWithCount(64));
        int credit = player.getStats().getValue(Stats.ITEM_PICKED_UP, amber.getItem()) - before;
        helper.assertTrue(split.getItem().getCount() == 1 && hasContents(pouch, slots)
                        && player.getInventory().getItem(1).getCount() == 64 && credit == 1,
                "Expected one amber in each location and one pickup credit, got " + credit);
        helper.succeed();
    }

    /** Checks the live menu and its component agree after a fossil pickup. */
    public static void aPickupWhileThePouchScreenIsOpenIsNotLost(GameTestHelper helper) {
        var player = playerWithPouch(helper);
        var menu = new FossilPouchMenu(1, player.getInventory(), 0);
        player.containerMenu = menu;
        var fossil = pouchSkulls(1, BiomeGroup.DESERT);
        var entity = pickupEntity(player, fossil.copy());
        entity.playerTouch(player);
        helper.assertTrue(entity.isRemoved() && ItemStack.matches(menu.getSlot(0).getItem(), fossil)
                        && hasContents(player.getMainHandItem(), List.of(fossil))
                        && player.getInventory().countItem(fossil.getItem()) == 0,
                "Open menu and pouch must both contain the single picked-up fossil");
        helper.succeed();
    }

    private static ItemEntity pickupEntity(Player player, ItemStack stack) {
        var entity = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(),
                stack);
        entity.setNoPickUpDelay();
        return entity;
    }

    /** Checks using a pouch on a Processor part fills only its compatible input stack. */
    public static void thePouchEmptiesIntoTheProcessor(GameTestHelper helper) {
        var core = new BlockPos(5, 1, 4);
        var processor = ProcessorFixtures.place(helper, core);
        var skulls = pouchSkulls(10, BiomeGroup.DESERT);
        var necks = FossilItem.create(EntityInit.TYRANNOSAURUS_REX.getId(), FossilPiece.NECK,
                Quality.PRISTINE, BiomeGroup.DESERT).copyWithCount(5);
        var amber = new ItemStack(ItemInit.AMBER_ITEM.get(), 3);
        var player = playerWithPouch(helper, skulls, necks, amber);
        var spectator = helper.makeMockPlayer(GameType.SPECTATOR);
        spectator.setItemInHand(InteractionHand.MAIN_HAND, player.getMainHandItem().copy());
        var before = spectator.getMainHandItem().copy();
        helper.assertTrue(!FossilPouchItem.tryEmptyInto(helper.getLevel(), spectator,
                        InteractionHand.MAIN_HAND, helper.absolutePos(core.above()))
                        && ItemStack.matches(spectator.getMainHandItem(), before)
                        && processor.getItem(ProcessorBlockEntity.SLOT_INPUT).isEmpty(),
                "A spectator used the pouch on the Processor");
        var stone = core.east();
        helper.setBlock(stone, Blocks.STONE);
        helper.assertTrue(!FossilPouchItem.tryEmptyInto(helper.getLevel(), player,
                InteractionHand.MAIN_HAND, helper.absolutePos(stone)), "Pouch consumed stone use");
        helper.assertTrue(FossilPouchItem.tryEmptyInto(helper.getLevel(), player,
                InteractionHand.MAIN_HAND, helper.absolutePos(core.above())), "Missed Processor");
        helper.assertTrue(ItemStack.matches(processor.getItem(ProcessorBlockEntity.SLOT_INPUT),
                        skulls) && hasContents(player.getMainHandItem(),
                        List.of(ItemStack.EMPTY, necks, amber)),
                "Expected ten skulls in the input, with five necks and three amber in the pouch");
        processor.setItem(ProcessorBlockEntity.SLOT_INPUT, necks.copyWithCount(63));
        var part = helper.absolutePos(core.above());
        FossilPouchItem.tryEmptyInto(helper.getLevel(), player, InteractionHand.MAIN_HAND, part);
        helper.assertTrue(ItemStack.matches(processor.getItem(ProcessorBlockEntity.SLOT_INPUT),
                        necks.copyWithCount(64)) && hasContents(player.getMainHandItem(),
                        List.of(ItemStack.EMPTY, necks.copyWithCount(4), amber)),
                "Expected only one matching neck to fit beside 63 necks");
        processor.setItem(ProcessorBlockEntity.SLOT_INPUT, ItemStack.EMPTY);
        var amberOnly = playerWithPouch(helper, amber);
        helper.assertTrue(FossilPouchItem.tryEmptyInto(helper.getLevel(), amberOnly,
                        InteractionHand.MAIN_HAND, part)
                        && processor.getItem(ProcessorBlockEntity.SLOT_INPUT).isEmpty()
                        && hasContents(amberOnly.getMainHandItem(), List.of(amber)),
                "The fossil pouch must keep its amber when emptied into the Processor");
        checkOpenPouchTransfer(helper, processor, part, skulls);
        helper.succeed();
    }

    private static void checkOpenPouchTransfer(GameTestHelper helper,
            ProcessorBlockEntity processor, BlockPos part, ItemStack skulls) {
        var level = helper.getLevel();
        var owner = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        // Menu packets stay in memory. Logging the mock in would also trigger species sync.
        var connection = new Connection(PacketFlow.SERVERBOUND);
        var channel = new EmbeddedChannel(connection);
        try {
            new ServerGamePacketListenerImpl(level.getServer(), connection, owner,
                    CommonListenerCookie.createInitial(owner.getGameProfile(), false));
            var pouch = new ItemStack(ItemInit.FOSSIL_POUCH.get());
            FossilPouchItem.insert(pouch, skulls.copy());
            owner.setItemInHand(InteractionHand.MAIN_HAND, pouch);
            pouch.getItem().use(level, owner, InteractionHand.MAIN_HAND);
            helper.assertTrue(owner.containerMenu instanceof FossilPouchMenu,
                    "Expected open pouch");
            FossilPouchItem.tryEmptyInto(level, owner, InteractionHand.MAIN_HAND, part);
            if (!(owner.containerMenu instanceof FossilPouchMenu)) {
                pouch.getItem().use(level, owner, InteractionHand.MAIN_HAND);
            }
            var menu = (FossilPouchMenu) owner.containerMenu;
            int moved = menu.insert(skulls.copyWithCount(1));
            int input = processor.getItem(ProcessorBlockEntity.SLOT_INPUT).getCount();
            helper.assertTrue(moved == 1 && input == skulls.getCount()
                            && hasContents(pouch, List.of(skulls.copyWithCount(1))),
                    "Expected the starting skulls in the Processor and one new skull in the pouch");
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    private static boolean hasContents(ItemStack pouch, List<ItemStack> expected) {
        return ItemContainerContents.fromItems(expected)
                .equals(pouch.get(DataComponents.CONTAINER));
    }

    private static Player playerWithPouch(GameTestHelper helper, ItemStack... stacks) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var pouch = new ItemStack(ItemInit.FOSSIL_POUCH.get());
        for (ItemStack stack : stacks) {
            FossilPouchItem.insert(pouch, stack.copy());
        }
        player.getInventory().setItem(0, pouch);
        return player;
    }

    private static ItemStack pouchSkulls(int count, BiomeGroup group) {
        return FossilItem.create(EntityInit.TYRANNOSAURUS_REX.getId(),
                FossilPiece.TYRANNOSAURUS_SKULL, Quality.COMMON, group).copyWithCount(count);
    }

    /** Checks that the server loaded at least one biome into each fossil group. */
    public static void everyBiomeGroupHoldsABiome(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        for (BiomeGroup group : BiomeGroup.values()) {
            helper.assertTrue(biomes.getTagOrEmpty(group.tag()).iterator().hasNext(),
                    "Empty fossil biome tag " + group.tag().location());
        }
        helper.succeed();
    }

    /** Checks the required vanilla members, the exclusions and an unlisted biome. */
    public static void vanillaBiomesResolveToTheSpecGroups(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        assertGroup(helper, biomes, BiomeGroup.DESERT, "desert");
        assertGroup(helper, biomes, BiomeGroup.BADLANDS, "badlands", "eroded_badlands",
                "wooded_badlands");
        assertGroup(helper, biomes, BiomeGroup.PLAINS, "plains", "sunflower_plains");
        assertGroup(helper, biomes, BiomeGroup.FOREST, "forest", "flower_forest", "birch_forest",
                "old_growth_birch_forest", "dark_forest", "pale_garden");
        assertGroup(helper, biomes, BiomeGroup.TAIGA, "taiga", "old_growth_pine_taiga",
                "old_growth_spruce_taiga");
        assertGroup(helper, biomes, BiomeGroup.HILLS, "windswept_hills", "windswept_gravelly_hills",
                "windswept_forest", "meadow", "cherry_grove", "stony_peaks");
        assertGroup(helper, biomes, BiomeGroup.SWAMP, "swamp", "mangrove_swamp");
        assertGroup(helper, biomes, BiomeGroup.RIVER, "river");
        assertGroup(helper, biomes, BiomeGroup.CAVES, "dripstone_caves", "lush_caves");
        assertGroup(helper, biomes, null, "jungle", "savanna", "ocean", "beach", "snowy_plains",
                "ice_spikes", "snowy_taiga", "grove", "snowy_slopes", "jagged_peaks",
                "frozen_peaks", "frozen_river", "stony_shore", "mushroom_fields", "deep_dark",
                "sulfur_caves", "the_void");
        helper.succeed();
    }

    /** Checks a cave that has no fossil group of its own. */
    public static void aBiomeOnlyInIsCaveGivesTheForestGroupUnderAForest(GameTestHelper helper) {
        var column = new BiomeColumn(helper, Biomes.FOREST);
        helper.assertTrue(column.group() == BiomeGroup.FOREST, "Expected forest fossils");
        helper.assertTrue(column.heightReads == 1, "Expected one surface lookup");
        helper.succeed();
    }

    /** Checks that a jungle stops fossils in the same cave. */
    public static void aBiomeOnlyInIsCaveGivesNoneUnderAJungle(GameTestHelper helper) {
        var column = new BiomeColumn(helper, Biomes.FOREST);
        helper.assertTrue(column.group() == BiomeGroup.FOREST, "Expected forest fossils");
        column.surface = column.biomes.getOrThrow(Biomes.JUNGLE);
        helper.assertTrue(column.group() == null, "Found fossils under a jungle");
        var forestCave = new ModCave(column.biomes, Set.of(BiomeGroup.FOREST.tag()));
        column.underground = forestCave;
        helper.assertTrue(column.group() == null, "A local forest tag overrode the jungle");
        column.surface = forestCave;
        helper.assertTrue(column.group() == null, "A second cave supplied a fossil group");
        helper.assertTrue(column.heightReads == 4, "Expected one surface lookup per cave");
        helper.succeed();
    }

    /** Checks the old result at every vanilla biome without consulting any surface. */
    public static void forEveryVanillaBiomeTheNewRuleGivesTheGroupOfTheOldRule(
            GameTestHelper helper) {
        var column = new BiomeColumn(helper, Biomes.FOREST);
        for (var key : column.biomes.registryKeySet()) {
            if (!key.identifier().getNamespace().equals("minecraft")) {
                continue;
            }
            column.underground = column.biomes.getOrThrow(key);
            BiomeGroup expected = BiomeGroup.of(column.underground);
            if (key == Biomes.LUSH_CAVES || key == Biomes.DRIPSTONE_CAVES) {
                expected = BiomeGroup.CAVES;
            } else if (key == Biomes.DEEP_DARK || key == Biomes.SULFUR_CAVES) {
                expected = null;
            }
            var actual = column.group();
            helper.assertTrue(actual == expected,
                    key + " gave " + actual + ", expected " + expected);
            helper.assertTrue(column.heightReads == 0, "Read the surface for " + key);
        }
        helper.succeed();
    }

    /** Checks that a jungle cannot suppress lush cave fossils. */
    public static void lushCavesStillGiveTheCaveGroup(GameTestHelper helper) {
        var column = new BiomeColumn(helper, Biomes.JUNGLE);
        var modCave = column.underground;
        column.underground = column.biomes.getOrThrow(Biomes.LUSH_CAVES);
        helper.assertTrue(column.group() == BiomeGroup.CAVES, "Expected lush cave fossils");
        column.underground = modCave;
        column.surface = column.biomes.getOrThrow(Biomes.LUSH_CAVES);
        helper.assertTrue(column.group() == BiomeGroup.CAVES, "Ignored lush caves at the surface");
        helper.succeed();
    }

    /** Checks that a forest cannot supply fossils to the deep dark. */
    public static void theDeepDarkGivesNoGroup(GameTestHelper helper) {
        var column = new BiomeColumn(helper, Biomes.FOREST);
        helper.assertTrue(column.group() == BiomeGroup.FOREST, "Expected forest fossils");
        column.underground = column.biomes.getOrThrow(Biomes.DEEP_DARK);
        helper.assertTrue(column.group() == null, "Found fossils in the deep dark");
        helper.succeed();
    }

    /** Checks the group on the ore placed by the amber feature. */
    public static void anAmberBlockInAModCaveStoresTheGroupOfTheLandAbove(GameTestHelper helper) {
        var column = new BiomeColumn(helper, Biomes.FOREST);
        helper.setBlock(BiomeColumn.ORIGIN, Blocks.STONE);
        var origin = column.origin;
        helper.assertTrue(FeatureInit.AMBER_ORE.get().tryVein(column, RandomSource.create(0),
                origin, DepthBand.JURASSIC), "No amber under the forest");
        var ore = helper.getLevel().getBlockState(origin);
        helper.assertTrue(ore.getBlock() instanceof AmberOreBlock
                        && ore.getValue(AmberOreBlock.BIOME_GROUP) == BiomeGroup.FOREST,
                "Expected forest amber at " + origin + ", got " + ore);
        helper.succeed();
    }

    /** Checks that the vein and its stone block both accept a forest species in a mod cave. */
    public static void aFossilBlockInAModCaveStoresTheGroupOfTheLandAbove(GameTestHelper helper) {
        var column = new BiomeColumn(helper, Biomes.FOREST);
        helper.setBlock(BiomeColumn.ORIGIN, Blocks.STONE);
        int y = column.origin.getY();
        var id = Constants.modLoc("tyrannosaurus_rex");
        var rex = new FossilTable.Entry(id, "cretaceous", new Band(y, y), 1,
                new Object2IntArrayMap<>(Map.of(BiomeGroup.FOREST, 100)),
                FossilSetReloadListener.sets().get(id), 0);
        var table = new FossilTable(List.of(rex), Map.of(), 1);
        var config = new FossilConfiguration(FossilForm.SINGLE_ORE, 0);

        helper.assertTrue(FeatureInit.FOSSIL_FEATURE.get().tryVein(column, RandomSource.create(0),
                column.surfacePos, BiomeGroup.FOREST, table, config, NO_EXPOSED_VEIN),
                "No fossil in the cave under the forest");
        var ore = helper.getLevel().getBlockState(column.origin);
        helper.assertTrue(ore.getBlock() instanceof FossilBlock
                        && ore.getValue(FossilBlock.BIOME_GROUP) == BiomeGroup.FOREST,
                "Expected a forest fossil at " + column.origin + ", got " + ore);
        helper.succeed();
    }

    /** A common cave with test tags. Leaves the level's registry intact. */
    private static final class ModCave extends Holder.Reference<Biome> {
        private static final TagKey<Biome> CAVE =
                TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath("c", "is_cave"));
        private final Set<TagKey<Biome>> extraTags;

        ModCave(Registry<Biome> biomes, Set<TagKey<Biome>> extraTags) {
            super(Type.STAND_ALONE, biomes, null, null);
            this.extraTags = Set.copyOf(extraTags);
        }

        @Override
        public boolean is(TagKey<Biome> tag) {
            return CAVE.equals(tag) || extraTags.contains(tag);
        }
    }

    /** Uses live chunks for ore placement and supplies two biomes in the same column. */
    private static final class BiomeColumn extends WorldGenRegion {
        private static final BlockPos ORIGIN = new BlockPos(10, 6, 10);
        private final BlockPos origin;
        private final BlockPos surfacePos;
        private final Registry<Biome> biomes;
        private Holder<Biome> underground;
        private Holder<Biome> surface;
        private int heightReads;

        BiomeColumn(GameTestHelper helper, ResourceKey<Biome> surfaceBiome) {
            // All chunk reads go to the test level, as in OreStructureGameTests.
            super(helper.getLevel(), StaticCache2D.create(0, 0, 0, (x, z) -> null),
                    ChunkPyramid.GENERATION_PYRAMID.getStepTo(ChunkStatus.FEATURES),
                    helper.getLevel().getChunkAt(helper.absolutePos(ORIGIN)));
            origin = helper.absolutePos(ORIGIN);
            surfacePos = origin.atY(origin.getY() + 16);
            biomes = getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
            underground = new ModCave(biomes, Set.of());
            surface = biomes.getOrThrow(surfaceBiome);
        }

        @Override
        public @Nullable ChunkAccess getChunk(int x, int z, ChunkStatus status, boolean load) {
            return getLevel().getChunkSource().getChunkNow(x, z);
        }

        @Override
        public int getHeight(Heightmap.Types type, int x, int z) {
            if (type != Heightmap.Types.WORLD_SURFACE || x != origin.getX() || z != origin.getZ()) {
                throw new AssertionError("Unexpected " + type + " lookup at " + x + ", " + z);
            }
            heightReads++;
            return surfacePos.getY();
        }

        @Override
        public Holder<Biome> getBiome(BlockPos pos) {
            return pos.equals(surfacePos) ? surface : underground;
        }

        @Nullable BiomeGroup group() {
            return VeinBiomes.groupAt(this, origin);
        }
    }

    /** Checks the vanilla biomes of each pigment class, also of the ones with two of the tags. */
    public static void theFivePigmentTagsHoldTheirVanillaBiomes(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        assertPigment(helper, biomes, PigmentClass.WHITE, "snowy_plains", "ice_spikes",
                "snowy_taiga", "grove", "snowy_slopes", "jagged_peaks", "frozen_peaks",
                "frozen_river", "snowy_beach");
        assertPigment(helper, biomes, PigmentClass.DARK, "jungle", "bamboo_jungle",
                "sparse_jungle", "dark_forest");
        assertPigment(helper, biomes, PigmentClass.RED, "badlands", "eroded_badlands",
                "wooded_badlands", "savanna", "savanna_plateau", "windswept_savanna");
        assertPigment(helper, biomes, PigmentClass.PALE, "desert", "beach");
        assertPigment(helper, biomes, PigmentClass.SHIFTS, "swamp", "mangrove_swamp", "lush_caves");
        assertPigment(helper, biomes, null, "plains", "forest", "pale_garden", "taiga",
                "windswept_hills", "river", "dripstone_caves", "ocean", "deep_dark", "the_void");
        helper.assertTrue(biomes.getOrThrow(Biomes.SNOWY_BEACH)
                .is(PigmentBiomes.tag(PigmentClass.PALE)), "A snowy beach is a beach too");
        helper.succeed();
    }

    /**
     * Mines a cave fossil and cave amber in lush caves, in dripstone caves and in the plains, where
     * a player can place an ore that Silk Touch gave. The Processor's samples remember the same.
     */
    public static void aMinedLushCavesFossilAndAmberRememberTheirBiomeAndAMovedOreDoesNot(
            GameTestHelper helper) {
        var slab = new Slab(helper, Biomes.LUSH_CAVES);
        var lushCaves = Biomes.LUSH_CAVES.identifier();
        ItemStack fossil = checkCaveDrops(slab, lushCaves);
        helper.assertTrue(ItemStack.isSameItemSameComponents(fossil,
                checkCaveDrops(slab, lushCaves)), "Two lush caves fossils do not stack");

        slab.refillBiome(Biomes.DRIPSTONE_CAVES);
        ItemStack plain = checkCaveDrops(slab, null);
        helper.assertTrue(!ItemStack.isSameItemSameComponents(fossil, plain),
                "A lush caves fossil stacks with one of the dripstone caves");
        slab.refillBiome(Biomes.PLAINS);
        ItemStack moved = checkCaveDrops(slab, null);
        helper.assertTrue(ItemStack.isSameItemSameComponents(plain, moved),
                "A moved ore gives another fossil than before");

        assertNoBiomeWithNoOrigin(helper);
        helper.succeed();
    }

    /** Mines both cave ores in the slab, checks what they remember and returns the fossil. */
    private static ItemStack checkCaveDrops(Slab slab, @Nullable Identifier biome) {
        var helper = slab.helper;
        var pick = new ItemStack(Items.IRON_PICKAXE);
        ItemStack fossil = mineAt(helper, caveFossilOre(), slab.center(), pick);
        var tube = ProcessorInput.fossilSample(fossil);
        for (DNAData data : List.of(DNAData.fromStack(fossil), tube)) {
            helper.assertTrue(data.getBiomeGroup() == BiomeGroup.CAVES
                            && Objects.equals(data.getBiome(), biome),
                    "Expected a cave fossil with the biome " + biome + ", got " + data.getBiome());
        }

        ItemStack amber = mineAt(helper, amberOre(BiomeGroup.CAVES), slab.center(), pick);
        var origin = new AmberOrigin(DepthBand.JURASSIC, BiomeGroup.CAVES,
                Optional.ofNullable(biome));
        helper.assertTrue(origin.equals(amber.get(DataComponentInit.AMBER_ORIGIN.get())),
                "Expected amber from " + origin + ", got " + amber.getComponents());
        var amberTube = AmberItem.rollSample(amber, slab.random, 100);
        helper.assertTrue(amberTube != null && amberTube.getBiomeGroup() == BiomeGroup.CAVES
                && Objects.equals(amberTube.getBiome(), biome), "The amber sample lost its biome");

        Component caves = Component.translatable("biome_group.projectnublar.caves");
        Component line = biome == null ? caves
                : Component.translatable("tooltip.projectnublar.group_and_biome", caves,
                        Component.translatableWithFallback("biome.minecraft.lush_caves",
                                "minecraft:lush_caves"));
        for (ItemStack stack : List.of(fossil, amber)) {
            var lines = stack.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null,
                    TooltipFlag.NORMAL);
            helper.assertTrue(lines.contains(line), "Expected " + line + " in " + lines);
        }
        return fossil;
    }

    /** Drops with no position, as a loot table of another mod can ask for them. */
    private static void assertNoBiomeWithNoOrigin(GameTestHelper helper) {
        var noOrigin = new ContextKeySet.Builder().required(LootContextParams.BLOCK_STATE).build();
        var fossilParams = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.BLOCK_STATE, caveFossilOre()).create(noOrigin);
        var fossil = FossilItemFunction.fossilItem().build().apply(ItemStack.EMPTY,
                new LootContext.Builder(fossilParams).create(Optional.empty()));
        var data = DNAData.fromStack(fossil);
        helper.assertTrue(data.getBiomeGroup() == BiomeGroup.CAVES && data.getBiome() == null,
                "A fossil with no position has the biome " + data.getBiome());

        var amberParams = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.BLOCK_STATE, amberOre(BiomeGroup.CAVES))
                .create(noOrigin);
        var amber = AmberItemFunction.amberItem().build().apply(
                new ItemStack(ItemInit.AMBER_ITEM.get()),
                new LootContext.Builder(amberParams).create(Optional.empty()));
        helper.assertTrue(new AmberOrigin(DepthBand.JURASSIC, BiomeGroup.CAVES)
                        .equals(amber.get(DataComponentInit.AMBER_ORIGIN.get())),
                "Amber with no position lost its group or has a biome");
    }

    /** Checks ordinary amber loot and the block state preserved by Silk Touch. */
    public static void amberOreDropsAmberWithItsOrigin(GameTestHelper helper) {
        for (FossilBase base : FossilBase.values()) {
            Block ore = FossilBlocks.amber(base);
            helper.assertTrue(ore.getStateDefinition().getPossibleStates().size() == 27,
                    "Expected 27 amber states for " + base);
        }
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        ItemStack amber = mineAmber(helper, pick);
        helper.assertTrue(amber.getItem() == ItemInit.AMBER_ITEM.get(), "Expected amber");
        var origin = new AmberOrigin(DepthBand.JURASSIC, BiomeGroup.RIVER);
        helper.assertTrue(origin.equals(amber.get(DataComponentInit.AMBER_ORIGIN.get())),
                "Amber lost its Jurassic river origin");
        helper.assertTrue(!amber.has(DataComponentInit.DNA_DATA.get()), "Amber already has DNA");
        assertStoneLeavesAmberUnchanged(helper, amber, pick);

        pick.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH), 1);
        ItemStack silkDrop = mineAmber(helper, pick);
        helper.assertTrue(silkDrop.getItem() == FossilBlocks.amber(FossilBase.STONE).asItem(),
                "Silk Touch should give stone amber ore");
        var state = silkDrop.get(DataComponents.BLOCK_STATE);
        helper.assertTrue(state != null && state.get(AmberOreBlock.DEPTH_BAND) == DepthBand.JURASSIC
                        && state.get(AmberOreBlock.BIOME_GROUP) == BiomeGroup.RIVER,
                "Silk Touch lost the ore's depth band or biome group");
        helper.succeed();
    }

    private static void assertStoneLeavesAmberUnchanged(GameTestHelper helper, ItemStack amber,
                                                       ItemStack pick) {
        var params = new LootParams.Builder(helper.getLevel())
                .withParameter(LootContextParams.BLOCK_STATE, Blocks.STONE.defaultBlockState())
                .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .withParameter(LootContextParams.TOOL, pick)
                .create(LootContextParamSets.BLOCK);
        var context = new LootContext.Builder(params).create(Optional.empty());
        ItemStack before = amber.copy();
        var function = AmberItemFunction.amberItem().build();
        function.apply(amber, context);
        ItemStack result = function.apply(amber, context);
        helper.assertTrue(result == amber && ItemStack.matches(result, before),
                "Applying the amber loot function to ordinary stone changed the stack");
    }

    /** Checks every normal tooltip line of mined amber, including the item's name. */
    public static void amberTooltipHidesTheSpecies(GameTestHelper helper) {
        ItemStack amber = mineAmber(helper, new ItemStack(Items.IRON_PICKAXE));
        var lines = amber.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null,
                TooltipFlag.NORMAL);
        helper.assertTrue(lines.size() == 3
                        && lines.getFirst().getString().equals(
                                Component.translatable("item.projectnublar.amber").getString())
                        && lines.get(1).equals(Component.translatable(
                                "tooltip.projectnublar.unknown_species"))
                        && lines.get(2).equals(Component.translatable(
                                "biome_group.projectnublar.river")),
                "Expected only Amber, Unknown species and River, got " + lines);
        helper.succeed();
    }

    /** Checks the registered species-specific state definitions across all three host stones. */
    public static void everySpeciesHasABlockForItsPiecesOnly(GameTestHelper helper) {
        int total = 0;
        for (Identifier species : SpeciesPieces.species()) {
            for (FossilBase base : FossilBase.values()) {
                FossilBlock ore = FossilBlocks.fossil(species, base);
                helper.assertTrue(ore != null, "Missing ore for " + species + " in " + base);
                var definition = ore.getStateDefinition();
                helper.assertTrue(definition.getProperty("piece") == ore.piece()
                        && ore.piece().getPossibleValues()
                        .equals(SpeciesPieces.of(species)), "Wrong pieces for " + ore);
                var defaults = ore.defaultBlockState();
                helper.assertTrue(defaults.getValue(ore.piece())
                                == SpeciesPieces.of(species).getFirst()
                                && defaults.getValue(FossilBlock.QUALITY) == Quality.COMMON
                                && defaults.getValue(FossilBlock.BIOME_GROUP) == BiomeGroup.DESERT,
                        "Wrong default state for " + ore);
                int count = definition.getPossibleStates().size();
                helper.assertTrue(count == SpeciesPieces.statesPerBlock(species),
                        "Wrong state count for " + ore + ": " + count);
                total += count;
            }
        }
        helper.assertTrue(FossilBlocks.fossilOres().size() == 21 && total == 5184,
                "Expected 21 fossil ores with 5184 states, got " + total + " states");
        helper.succeed();
    }

    /** Checks the Silk Touch item's copied properties and its actual placement in the level. */
    public static void silkTouchDropsTheOreWithItsState(GameTestHelper helper) {
        BlockState ore = velociraptorOre();
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH), 1);
        ItemStack drop = mineFossil(helper, ore, pick);
        helper.assertTrue(drop.getItem() == ore.getBlock().asItem(), "Expected the ore item");
        var copied = drop.get(DataComponents.BLOCK_STATE);
        helper.assertTrue(copied != null && copied.properties().equals(Map.of(
                "piece", "velociraptor_skull", "quality", "pristine", "biome_group", "badlands")),
                "Wrong Silk Touch state: " + copied);
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, drop, hit);
        ((BlockItem) drop.getItem()).place(context);
        helper.assertTrue(helper.getLevel().getBlockState(pos).equals(ore),
                "Placing the Silk Touch drop lost its state");
        helper.succeed();
    }

    /** Checks that normal mining yields one fossil with the mined skull's identity. */
    public static void aMinedOreGivesItsFossil(GameTestHelper helper) {
        ItemStack drop = mineFossil(helper, velociraptorOre(), new ItemStack(Items.IRON_PICKAXE));
        var dna = drop.get(DataComponentInit.DNA_DATA.get());
        helper.assertTrue(drop.getItem() == ItemInit.FOSSIL_ITEM.get() && dna != null
                        && dna.getEntityType() == EntityInit.VELOCIRAPTOR.get()
                        && dna.getFossilPiece() == FossilPiece.VELOCIRAPTOR_SKULL
                        && dna.getQuality() == Quality.PRISTINE,
                "Expected a pristine Velociraptor skull, got " + drop);
        helper.succeed();
    }

    /** Checks that a fossil tube names its species once and lists its decimal percentage only. */
    public static void aFossilTubeShowsSpeciesPercentAndState(GameTestHelper helper) {
        DNAData sample = new DNAData();
        sample.setEntityType(EntityInit.TYRANNOSAURUS_REX.get());
        sample.setDnaPercentage(0.345);
        sample.setSource(DnaSource.FOSSIL);
        sample.setState(DnaState.IDENTIFIED);
        ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        sample.saveTo(tube);
        var lines = tube.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null,
                TooltipFlag.NORMAL);
        var name = Component.translatable("item.projectnublar.test_tube2",
                EntityInit.TYRANNOSAURUS_REX.get().getDescription());
        helper.assertTrue(tube.getHoverName().equals(name) && lines.size() == 2
                        && lines.getFirst().getString().equals(name.getString())
                        && lines.get(1).equals(Component.translatable(
                                "tooltip.projectnublar.dna_percent", "34.5")),
                "Unexpected fossil tube name or tooltip " + lines);

        var loaded = loadTube(helper, sampleSavedBy0033("projectnublar:tyrannosaurus_rex"));
        helper.assertTrue(ItemStack.isSameItemSameComponents(loaded, tube)
                        && loaded.getHoverName().equals(name),
                "A tube saved by 0.0.33 loads as " + loaded.getHoverName().getString() + " with "
                        + loaded.getComponentsPatch());

        var savedParrot = sampleSavedBy0033("minecraft:parrot");
        savedParrot.putString("variant", "red_blue");
        var parrot = loadTube(helper, savedParrot);
        helper.assertTrue(parrot.getHoverName().equals(Component.translatable(
                        "item.projectnublar.test_tube2", EntityTypes.PARROT.getDescription())),
                "A red parrot's tube is named " + parrot.getHoverName().getString());
        helper.succeed();
    }

    /** Returns the saved form of an identified 34.5 % fossil sample, with the keys of 0.0.33. */
    private static CompoundTag sampleSavedBy0033(String entityType) {
        var sample = new CompoundTag();
        sample.putInt("version", 1);
        sample.putString("entityType", entityType);
        sample.putDouble("dnaPercentage", 0.345);
        sample.putString("source", "fossil");
        sample.putString("state", "identified");
        return sample;
    }

    /** Loads a saved test tube stack that holds the saved sample. */
    private static ItemStack loadTube(GameTestHelper helper, CompoundTag sample) {
        var components = new CompoundTag();
        components.put("projectnublar:dna_data", sample);
        var stack = new CompoundTag();
        stack.putString("id", "projectnublar:test_tube");
        stack.putInt("count", 1);
        stack.put("components", components);
        var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        return ItemStack.CODEC.parse(ops, stack).getOrThrow();
    }

    /** Checks that even a species-bearing variant cannot reveal an unidentified amber sample. */
    public static void anAmberTubeHidesItsSpecies(GameTestHelper helper) {
        DNAData sample = new DNAData();
        sample.setEntityType(EntityInit.VELOCIRAPTOR.get());
        sample.setVariant("velociraptor");
        sample.setDnaPercentage(0.5175);
        sample.setSource(DnaSource.AMBER);
        sample.setState(DnaState.UNIDENTIFIED);
        ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        sample.saveTo(tube);
        var name = Component.translatable("item.projectnublar.test_tube_unidentified");
        var lines = tube.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null,
                TooltipFlag.NORMAL);
        helper.assertTrue(tube.getHoverName().equals(name) && lines.size() == 2
                        && lines.getFirst().getString().equals(name.getString())
                        && lines.get(1).equals(Component.translatable(
                                "tooltip.projectnublar.dna_percent", "51.75")),
                "Unexpected unidentified tube name or tooltip " + lines);
        helper.succeed();
    }

    /** Mines 200 skulls of each quality with each tool and checks every single drop. */
    public static void fossilDropsFollowToolAndQuality(GameTestHelper helper) {
        var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var pick = new ItemStack(Items.IRON_PICKAXE);
        var silk = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(enchantments.getOrThrow(Enchantments.SILK_TOUCH), 1);
        var fortune = new ItemStack(Items.IRON_PICKAXE);
        fortune.enchant(enchantments.getOrThrow(Enchantments.FORTUNE), 3);
        var level = helper.getLevel();
        var random = RandomSource.create(0);
        for (Quality quality : Quality.values()) {
            var ore = rexOre(FossilPiece.TYRANNOSAURUS_SKULL, quality);
            var loot = level.getServer().reloadableRegistries()
                    .getLootTable(ore.getBlock().getLootTable().orElseThrow());
            var params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.BLOCK_STATE, ore)
                    .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                    .withParameter(LootContextParams.TOOL, fortune)
                    .create(LootContextParamSets.BLOCK);
            int raised = 0;
            boolean extraSeen = false;
            for (int roll = 0; roll < 200; roll++) {
                Quality normal = checkSkullDrop(helper, mineFossil(helper, ore, pick));
                helper.assertTrue(normal == quality, "Plain pick changed " + quality);
                ItemStack oreItem = mineFossil(helper, ore, silk);
                var copied = oreItem.get(DataComponents.BLOCK_STATE);
                helper.assertTrue(oreItem.getItem() == ore.getBlock().asItem() && copied != null
                                && copied.get(((FossilBlock) ore.getBlock()).piece())
                                        == FossilPiece.TYRANNOSAURUS_SKULL
                                && copied.get(FossilBlock.BIOME_GROUP) == BiomeGroup.DESERT
                                && copied.get(FossilBlock.QUALITY) == quality,
                        "Silk Touch lost the skull state: " + copied);
                // Vanilla's ore formula: Fortune III multiplies the one fossil by 1 to 4.
                var drops = loot.getRandomItems(params, random);
                int count = drops.size() == 1 ? drops.getFirst().getCount() : 0;
                helper.assertTrue(count >= 1 && count <= 4,
                        "Fortune III should drop one stack of 1 to 4 skulls, got " + drops);
                extraSeen |= count > 1;
                Quality result = checkSkullDrop(helper, drops.getFirst());
                helper.assertTrue(result == quality || result == quality.up(),
                        "Fortune changed " + quality + " to " + result);
                if (result != quality) {
                    raised++;
                }
            }
            boolean inRange = quality == Quality.PRISTINE ? raised == 0
                    : raised >= 27 && raised <= 63;
            helper.assertTrue(inRange,
                    "Fortune III raised " + raised + " of 200 " + quality + " skulls");
            helper.assertTrue(extraSeen,
                    "Fortune III never dropped more than one " + quality + " skull in 200 breaks");
        }
        helper.succeed();
    }

    private static Quality checkSkullDrop(GameTestHelper helper, ItemStack drop) {
        var data = drop.get(DataComponentInit.DNA_DATA.get());
        helper.assertTrue(drop.getItem() == ItemInit.FOSSIL_ITEM.get() && data != null
                        && data.getEntityType() == EntityInit.TYRANNOSAURUS_REX.get()
                        && data.getFossilPiece() == FossilPiece.TYRANNOSAURUS_SKULL
                        && data.getBiomeGroup() == BiomeGroup.DESERT
                        && data.getSource() == DnaSource.FOSSIL
                        && data.getState() == DnaState.IDENTIFIED,
                "Expected an identified desert T. rex skull fossil, got " + drop);
        return data.getQuality();
    }

    /** Compares mined skull and neck yields and checks the complete skull tooltip. */
    public static void aSpecialPieceYieldsOneAndAHalfTimes(GameTestHelper helper) {
        var pick = new ItemStack(Items.IRON_PICKAXE);
        var skull = mineFossil(helper, rexOre(FossilPiece.TYRANNOSAURUS_SKULL, Quality.PRISTINE),
                pick);
        var neck = mineFossil(helper, rexOre(FossilPiece.NECK, Quality.PRISTINE), pick);
        double skullYield = DNAData.fromStack(skull).getDnaPercentage();
        double neckYield = DNAData.fromStack(neck).getDnaPercentage();
        helper.assertTrue(Math.abs(skullYield - 0.45) <= 0.0001
                        && Math.abs(neckYield - 0.30) <= 0.0001,
                "Expected skull 0.45 and neck 0.30, got " + skullYield + " and " + neckYield);
        var lines = skull.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null,
                TooltipFlag.NORMAL);
        helper.assertTrue(lines.subList(1, lines.size()).equals(List.of(
                        EntityInit.TYRANNOSAURUS_REX.get().getDescription(),
                        Component.translatable("piece.projectnublar.tyrannosaurus_skull"),
                        Component.translatable("quality.projectnublar.pristine"),
                        Component.translatable("biome_group.projectnublar.desert"),
                        Component.translatable("tooltip.projectnublar.dna_yield", "45"))),
                "Unexpected pristine skull tooltip " + lines);
        helper.succeed();
    }

    /** Checks every displayed fossil in order, followed by the single amber stack. */
    public static void theFossilItemsTabHoldsEveryFossilInFourQualities(GameTestHelper helper) {
        var tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(
                Constants.modLoc("projectnublar_fossil_items"));
        helper.assertTrue(tab != null, "Missing Fossil Items tab");
        var level = helper.getLevel();
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), false,
                level.registryAccess()));
        var stacks = tab.getDisplayItems();
        helper.assertTrue(stacks.size() == 193, "Expected 193 tab entries, got " + stacks.size());
        var entries = stacks.iterator();
        for (Identifier species : SpeciesPieces.species()) {
            for (FossilPiece piece : SpeciesPieces.of(species)) {
                for (Quality quality : Quality.values()) {
                    var stack = entries.next();
                    var type = BuiltInRegistries.ENTITY_TYPE.getValue(species);
                    helper.assertTrue(stack.getItem() == ItemInit.FOSSIL_ITEM.get()
                                    && FossilItem.species(stack) == type
                                    && FossilItem.piece(stack) == piece
                                    && FossilItem.quality(stack) == quality
                                    && FossilItem.biomeGroup(stack) == null,
                            "Expected tab entry " + species + " " + piece + " " + quality);
                }
            }
        }
        var last = entries.next();
        helper.assertTrue(last.getItem() == ItemInit.AMBER_ITEM.get() && !entries.hasNext(),
                "Expected amber as the final entry");
        checkInvalidFossilInputs(helper);
        helper.succeed();
    }

    private static void checkInvalidFossilInputs(GameTestHelper helper) {
        var unknown = Constants.modLoc("no_such_species");
        try {
            FossilItem.create(unknown, FossilPiece.NECK, Quality.COMMON, null);
            helper.fail("Created a fossil for " + unknown);
        } catch (IllegalArgumentException expected) {
            helper.assertTrue(expected.getMessage().contains(unknown.toString()),
                    "Missing species ID in error: " + expected);
        }
        var rex = EntityInit.TYRANNOSAURUS_REX.getId();
        try {
            FossilItem.create(rex, null, Quality.COMMON, null);
            helper.fail("Created a fossil without a piece");
        } catch (NullPointerException expected) {
            helper.assertTrue("piece".equals(expected.getMessage()), "Wrong error: " + expected);
        }
        try {
            FossilItem.create(rex, FossilPiece.NECK, null, null);
            helper.fail("Created a fossil without a quality");
        } catch (NullPointerException expected) {
            helper.assertTrue("quality".equals(expected.getMessage()), "Wrong error: " + expected);
        }
    }

    /** Checks the translated name and tooltip of a skull decoded from pre-F1.1 sample data. */
    public static void aFossilNamesQualitySpeciesAndPiece(GameTestHelper helper) {
        var saved = new CompoundTag();
        saved.putString("entityType", "projectnublar:tyrannosaurus_rex");
        saved.putString("fossilPiece", "tyrannosaurus_skull");
        saved.putString("quality", "common");
        var stack = new ItemStack(ItemInit.FOSSIL_ITEM.get());
        DNAData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().saveTo(stack);
        var quality = Component.translatable("quality.projectnublar.common");
        var species = EntityInit.TYRANNOSAURUS_REX.get().getDescription();
        var piece = Component.translatable("piece.projectnublar.tyrannosaurus_skull");
        var name = Component.translatable("item.projectnublar.fossil", quality, species, piece)
                .withStyle(Quality.COMMON.getColor());
        helper.assertTrue(stack.getHoverName().equals(name),
                "Expected quality, species and saved piece in the common colour: "
                        + stack.getHoverName());
        var lines = stack.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null,
                TooltipFlag.NORMAL);
        helper.assertTrue(lines.subList(1, lines.size()).equals(List.of(
                        species, piece, quality,
                        Component.translatable("tooltip.projectnublar.dna_yield", "15"))),
                "Unexpected legacy skull tooltip " + lines);

        saved.putString("quality", "removed_quality");
        DNAData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow().saveTo(stack);
        lines = stack.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null,
                TooltipFlag.NORMAL);
        helper.assertTrue(lines.subList(1, lines.size()).equals(List.of(species, piece)),
                "Unexpected tooltip for a skull with an unknown quality " + lines);

        var plain = new ItemStack(ItemInit.FOSSIL_ITEM.get());
        checkPlainFossil(helper, plain);
        DNAData.CODEC.parse(NbtOps.INSTANCE, new CompoundTag()).getOrThrow().saveTo(plain);
        checkPlainFossil(helper, plain);
        helper.succeed();
    }

    /** A 16 by 8 by 16 volume inside this test's arena. */
    private static final class Slab {
        private final GameTestHelper helper;
        private final BlockPos start;
        private final RandomSource random = RandomSource.create(0);

        Slab(GameTestHelper helper) {
            this(helper, Biomes.DESERT);
        }

        Slab(GameTestHelper helper, BlockPos start) {
            this.helper = helper;
            this.start = start;
        }

        Slab(GameTestHelper helper, ResourceKey<Biome> biome) {
            this(helper, helper.absolutePos(new BlockPos(2, 2, 2)));
            refillBiome(biome);
            fill(Blocks.STONE);
        }

        /** Gives the whole slab another biome. */
        void refillBiome(ResourceKey<Biome> biome) {
            // The block biome lookup can sample a neighboring four-block biome cell.
            int pad = QuartPos.SIZE;
            fillBiome(start.offset(-pad, -pad, -pad), start.offset(15 + pad, 7 + pad, 15 + pad),
                    biome);
        }

        void fillBiome(BlockPos from, BlockPos to, ResourceKey<Biome> biome) {
            var level = helper.getLevel();
            var biomes = level.registryAccess().lookupOrThrow(Registries.BIOME);
            var filled = FillBiomeCommand.fill(level, from, to, biomes.getOrThrow(biome));
            helper.assertTrue(filled.right().isEmpty(), "Could not fill biome " + biome);
        }

        BlockPos center() {
            return start.offset(8, 4, 8);
        }

        BlockPos position(int index) {
            return start.offset(index % 16, index / 256, index / 16 % 16);
        }

        Iterable<BlockPos> positions() {
            return BlockPos.betweenClosed(start, start.offset(15, 7, 15));
        }

        void fill(Block host) {
            for (var pos : positions()) {
                helper.getLevel().setBlock(pos, host.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        List<BlockState> fossils() {
            var states = new ArrayList<BlockState>();
            for (var pos : positions()) {
                var state = helper.getLevel().getBlockState(pos);
                if (state.getBlock() instanceof FossilBlock) {
                    states.add(state);
                }
            }
            return states;
        }

        FossilTable.Entry entry(String name, int percent) {
            return entry(name, percent, new Band(start.getY(), start.getY() + 7));
        }

        FossilTable.Entry entry(String name, int percent, Band depth) {
            var id = Constants.modLoc(name);
            // The test species, T. rex and Velociraptor, are both Cretaceous.
            return new FossilTable.Entry(id, "cretaceous", depth, 1,
                    new Object2IntArrayMap<>(Map.of(BiomeGroup.DESERT, percent)),
                    FossilSetReloadListener.sets().get(id), 0);
        }

        FossilTable table(int percent) {
            return new FossilTable(List.of(entry("tyrannosaurus_rex", percent)), Map.of(), 1);
        }

        /** Places a vein of the table's one species at {@code pos}, without the try's pick. */
        boolean place(FossilForm form, BlockPos pos, BiomeGroup group, FossilTable table) {
            return FeatureInit.FOSSIL_FEATURE.get().placeVein(helper.getLevel(), random, pos,
                    group, table.species().getFirst(), table.maxPeriodRarity(),
                    new FossilConfiguration(form, 0));
        }
    }

    /** Checks the snapshot published at server startup. */
    public static void serverPublishesSixFossilSpecies(GameTestHelper helper) {
        helper.assertTrue(FossilTable.current().species().size() == 7,
                "Expected seven published species, got " + FossilTable.current().species());
        helper.succeed();
    }

    /** Checks 1,000 independent single-block attempts against the 75% target. */
    public static void fossilOreAmountMatchesTheTarget(GameTestHelper helper) {
        var slab = new Slab(helper);
        var table = slab.table(75);
        for (int i = 0; i < 1000; i++) {
            slab.place(FossilForm.SINGLE_ORE, slab.position(i), BiomeGroup.DESERT, table);
        }
        int count = slab.fossils().size();
        helper.assertTrue(count >= 600 && count <= 900, "Expected 750 ± 20%, got " + count);
        assertSingleOreKeepsBaseQuality(helper, slab);
        helper.succeed();
    }

    private static void assertSingleOreKeepsBaseQuality(GameTestHelper helper, Slab slab) {
        var table = slab.table(100);
        var expected = RandomSource.create(0);
        for (int seed = 0; seed < 200; seed++) {
            expected.setSeed(seed);
            expected.nextDouble(); // Accept the vein before drawing its base quality.
            var base = QualitySpread.base(
                    q -> NublarConfig.getQuality(q.getName()).weight().getAsInt(), expected);
            var origin = slab.center();
            helper.getLevel().setBlock(origin, Blocks.STONE.defaultBlockState(),
                    Block.UPDATE_CLIENTS);
            slab.random.setSeed(seed);
            helper.assertTrue(slab.place(FossilForm.SINGLE_ORE, origin, BiomeGroup.DESERT, table)
                            && helper.getLevel().getBlockState(origin)
                                    .getValue(FossilBlock.QUALITY) == base,
                    "Single ore changed its base quality for seed " + seed);
        }
    }

    /** Checks the configured feature's biome lookup and an unlisted group in an injected table. */
    public static void noFossilOreInAnUnlistedBiome(GameTestHelper helper) {
        var slab = new Slab(helper, Biomes.THE_VOID);
        var level = helper.getLevel();
        var single = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                .getValueOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE,
                        Constants.modLoc("single_ore")));
        var table = slab.table(100);
        for (int i = 0; i < 200; i++) {
            var pos = slab.position(i);
            helper.assertTrue(BiomeGroup.of(level.getBiome(pos)) == null, "Expected void biome");
            helper.assertTrue(!single.place(level, level.getChunkSource().getGenerator(),
                    slab.random, pos), "Configured fossil generated in the void");
            slab.place(FossilForm.SINGLE_ORE, pos, BiomeGroup.SWAMP, table);
        }
        helper.assertTrue(slab.fossils().isEmpty(), "Found fossil in an unlisted biome");
        slab.fillBiome(slab.start.offset(8, 0, 0), slab.start.offset(15, 7, 15), Biomes.DESERT);
        for (var origin : slab.positions()) {
            if (BiomeGroup.of(level.getBiome(origin)) == BiomeGroup.DESERT) {
                slab.place(FossilForm.SMALL_CLUSTER, origin, BiomeGroup.DESERT, table);
            }
        }
        helper.assertTrue(!slab.fossils().isEmpty(), "Expected fossils on the desert side");
        for (var pos : slab.positions()) {
            if (BiomeGroup.of(level.getBiome(pos)) == null) {
                helper.assertTrue(level.getBlockState(pos).is(Blocks.STONE),
                        "Desert fossil vein crossed into the void at " + pos);
            }
        }
        var plains = new Slab(helper, Biomes.PLAINS);
        var destination = plains.center();
        helper.assertTrue(BiomeGroup.of(level.getBiome(destination)) == BiomeGroup.PLAINS,
                "Expected a plains destination");
        // Inject an accepted desert origin to isolate the destination check.
        helper.assertTrue(!plains.place(FossilForm.SINGLE_ORE, destination, BiomeGroup.DESERT,
                        plains.table(100)) && level.getBlockState(destination).is(Blocks.STONE),
                "Desert-only species placed a fossil in plains");
        helper.succeed();
    }

    /** Checks twenty full tries: each fills its vein with one species, inside its depth band. */
    public static void aVeinHoldsOneSpecies(GameTestHelper helper) {
        var slab = new Slab(helper);
        var level = helper.getLevel();
        int bottom = slab.start.getY();
        // One period with two species: each try picks one, then a height in that species' band.
        var rex = slab.entry("tyrannosaurus_rex", 100, new Band(bottom, bottom + 5));
        var raptor = slab.entry("velociraptor", 100, new Band(bottom + 3, bottom + 7));
        var table = new FossilTable(List.of(rex, raptor), Map.of(), 1);
        var config = new FossilConfiguration(FossilForm.SMALL_CLUSTER, 0);
        var observed = new HashSet<Identifier>();
        for (int i = 0; i < 20; i++) {
            slab.fill(Blocks.STONE);
            var origin = slab.start.offset(2 + i % 4 * 4, 0, 2 + i / 4 * 3);
            helper.assertTrue(FeatureInit.FOSSIL_FEATURE.get().tryVein(level, slab.random, origin,
                    BiomeGroup.DESERT, table, config, NO_EXPOSED_VEIN),
                    "Expected a populated vein at " + origin);
            var veinSpecies = new HashSet<Identifier>();
            for (var pos : slab.positions()) {
                if (level.getBlockState(pos).getBlock() instanceof FossilBlock block) {
                    var depth = block.species().equals(rex.species()) ? rex.depth()
                            : raptor.depth();
                    helper.assertTrue(pos.getY() >= depth.minY() && pos.getY() <= depth.maxY(),
                            block.species() + " fossil outside its depth band at " + pos);
                    veinSpecies.add(block.species());
                }
            }
            helper.assertTrue(veinSpecies.size() == 1, "Expected one species, got " + veinSpecies);
            observed.addAll(veinSpecies);
        }
        helper.assertTrue(observed.size() >= 2,
                "Expected two species across veins, got " + observed);
        helper.succeed();
    }

    /** Checks that a vein takes the biome group of its own height, not of the column height. */
    public static void aVeinTakesTheGroupOfItsOwnHeight(GameTestHelper helper) {
        var slab = new Slab(helper);
        var level = helper.getLevel();
        var column = slab.start.offset(8, 2, 8);
        var vein = column.above(16);
        // A badlands layer above the desert slab, far enough that the biome lookup's blur
        // cannot mix the two heights.
        slab.fillBiome(vein.offset(-8, -6, -8), vein.offset(8, 6, 8), Biomes.BADLANDS);
        helper.assertTrue(BiomeGroup.of(level.getBiome(column)) == BiomeGroup.DESERT
                        && BiomeGroup.of(level.getBiome(vein)) == BiomeGroup.BADLANDS,
                "Expected desert at the column height and badlands at the vein height");
        var rex = slab.entry("tyrannosaurus_rex", 100, new Band(vein.getY(), vein.getY()));
        // Desert 100 % and badlands 50 %: the vein chance must use the badlands share.
        var percents = new Object2IntArrayMap<>(Map.of(BiomeGroup.DESERT, 100,
                BiomeGroup.BADLANDS, 50));
        var table = new FossilTable(List.of(new FossilTable.Entry(rex.species(), rex.period(),
                rex.depth(), 1, percents, rex.set(), 0)), Map.of(), 1);
        var config = new FossilConfiguration(FossilForm.SINGLE_ORE, 0);
        int placed = 0;
        for (int i = 0; i < 200; i++) {
            level.setBlock(vein, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (FeatureInit.FOSSIL_FEATURE.get().tryVein(level, slab.random, column,
                    BiomeGroup.DESERT, table, config, NO_EXPOSED_VEIN)) {
                placed++;
                var group = level.getBlockState(vein).getValue(FossilBlock.BIOME_GROUP);
                helper.assertTrue(group == BiomeGroup.BADLANDS,
                        "The vein took the group " + group + ", not that of its own height");
            }
        }
        level.setBlock(vein, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        helper.assertTrue(placed >= 60 && placed <= 140,
                "Expected about 100 of 200 veins at the badlands 50 %, got " + placed);
        helper.succeed();
    }

    /**
     * Checks D553 on twenty tries, each made twice from one random seed: with the exposed-vein
     * chance 0 the vein stays at its place and touches no air; with the chance 1 it moves to the
     * wall of a cave room beside it, touches air, stays inside its band, and holds the same
     * pieces and qualities as the vein that stayed.
     */
    public static void aVeinThatSeeksAirTouchesAirAndKeepsItsSize(GameTestHelper helper) {
        var slab = new Slab(helper);
        var level = helper.getLevel();
        var origin = slab.center();
        // Two layers in the slab's middle: no vein block reaches the slab's top or bottom face.
        var band = new Band(origin.getY() - 1, origin.getY());
        var area = AirSeek.area(origin, band.minY(), band.maxY());
        var table = new FossilTable(List.of(slab.entry("tyrannosaurus_rex", 100, band)),
                Map.of(), 1);
        var config = new FossilConfiguration(FossilForm.SMALL_CLUSTER, 0);
        for (int seed = 0; seed < 20; seed++) {
            List<String> stayed = List.of();
            for (boolean seeksAir : new boolean[] {false, true}) {
                double chance = seeksAir ? 1.0 : NO_EXPOSED_VEIN;
                slab.fill(Blocks.STONE);
                carveCaveRoom(level, origin, area);
                slab.random.setSeed(seed);
                helper.assertTrue(FeatureInit.FOSSIL_FEATURE.get().tryVein(level, slab.random,
                        origin, BiomeGroup.DESERT, table, config, chance),
                        "Expected a vein for seed " + seed + " at the chance " + chance);
                var pieces = new ArrayList<String>();
                int touchingAir = 0;
                for (var pos : slab.positions()) {
                    var state = level.getBlockState(pos);
                    if (state.getBlock() instanceof FossilBlock block) {
                        helper.assertTrue(pos.getY() >= band.minY() && pos.getY() <= band.maxY(),
                                "Fossil outside its band at " + pos);
                        pieces.add(state.getValue(block.piece()) + " "
                                + state.getValue(FossilBlock.QUALITY));
                        touchingAir += touchesAir(level, pos) ? 1 : 0;
                    }
                }
                Collections.sort(pieces);
                if (seeksAir) {
                    helper.assertTrue(touchingAir > 0 && pieces.equals(stayed), "Expected "
                            + stayed + " with one touching air, got " + pieces + " and "
                            + touchingAir + ", seed " + seed);
                } else {
                    helper.assertTrue(touchingAir == 0, "A vein that stays touched air, seed "
                            + seed);
                    stayed = pieces;
                }
            }
        }
        helper.succeed();
    }

    /**
     * Checks that a vein seeks air only in its own biome group (D553). The only air in reach lies
     * past a wall of badlands, so a desert vein with the exposed-vein chance 1 stays at its place
     * and touches no air, though its species is listed in badlands too.
     */
    public static void aVeinSeeksAirOnlyInItsOwnBiomeGroup(GameTestHelper helper) {
        var slab = new Slab(helper);
        var level = helper.getLevel();
        var origin = slab.center();
        var band = new Band(origin.getY() - 1, origin.getY());
        var area = AirSeek.area(origin, band.minY(), band.maxY());
        var reach = area.inflatedBy(1);
        for (var pos : BlockPos.betweenClosed(reach.minX(), reach.minY(), reach.minZ(),
                reach.maxX(), reach.maxY(), reach.maxZ())) {
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        // Badlands from 6 blocks out on the side with the most room. A block's biome lookup
        // reads its own 4-block cell or the next one, so the origin still reads desert.
        boolean east = area.maxX() - origin.getX() >= origin.getX() - area.minX();
        int step = east ? 1 : -1;
        int edge = east ? reach.maxX() : reach.minX();
        int pad = QuartPos.SIZE;
        int near = origin.getX() + 6 * step;
        int far = edge + pad * step;
        slab.fillBiome(new BlockPos(Math.min(near, far), band.minY() - pad, area.minZ() - pad),
                new BlockPos(Math.max(near, far), band.maxY() + pad, area.maxZ() + pad),
                Biomes.BADLANDS);
        int wall = origin.getX() + 5 * step;
        while (!readsOnlyBadlands(level, wall, area)) {
            wall += step;
            helper.assertTrue(wall != edge, "No layer of the area reads only badlands");
        }
        for (int x = wall + step; x != edge + step; x += step) {
            for (int z = area.minZ(); z <= area.maxZ(); z++) {
                for (int y = band.minY(); y <= band.maxY(); y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(),
                            Block.UPDATE_CLIENTS);
                }
            }
        }
        helper.assertTrue(BiomeGroup.of(level.getBiome(origin)) == BiomeGroup.DESERT,
                "Expected desert at the vein");

        var rex = slab.entry("tyrannosaurus_rex", 100, band);
        var percents = new Object2IntArrayMap<>(Map.of(BiomeGroup.DESERT, 100,
                BiomeGroup.BADLANDS, 100));
        var table = new FossilTable(List.of(new FossilTable.Entry(rex.species(), rex.period(),
                rex.depth(), 1, percents, rex.set(), 0)), Map.of(), 1);
        helper.assertTrue(FeatureInit.FOSSIL_FEATURE.get().tryVein(level, slab.random, origin,
                BiomeGroup.DESERT, table, new FossilConfiguration(FossilForm.SMALL_CLUSTER, 0),
                1.0), "Expected a vein");
        for (var pos : BlockPos.betweenClosed(reach.minX(), reach.minY(), reach.minZ(),
                reach.maxX(), reach.maxY(), reach.maxZ())) {
            helper.assertTrue(!(level.getBlockState(pos).getBlock() instanceof FossilBlock)
                    || !touchesAir(level, pos), "The vein moved to badlands air at " + pos);
        }
        helper.succeed();
    }

    /** Whether every block of the area's layers at this x reads a badlands biome. */
    private static boolean readsOnlyBadlands(ServerLevel level, int x, BoundingBox area) {
        for (int z = area.minZ(); z <= area.maxZ(); z++) {
            for (int y = area.minY(); y <= area.maxY(); y++) {
                if (BiomeGroup.of(level.getBiome(new BlockPos(x, y, z))) != BiomeGroup.BADLANDS) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Cuts a room of air through the search area's layers, on the side of {@code origin} with
     * the most room and at least 4 blocks from it, so a vein grown at {@code origin} never meets
     * it. That side holds at least 8 columns, since the area is cut to one 16-block chunk.
     */
    private static void carveCaveRoom(ServerLevel level, BlockPos origin, BoundingBox area) {
        boolean east = area.maxX() - origin.getX() >= origin.getX() - area.minX();
        int nearX = east ? origin.getX() + 4 : origin.getX() - 4;
        int farX = east ? area.maxX() : area.minX();
        for (var pos : BlockPos.betweenClosed(Math.min(nearX, farX), area.minY(), area.minZ(),
                Math.max(nearX, farX), area.maxY(), area.maxZ())) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private static boolean touchesAir(ServerLevel level, BlockPos pos) {
        for (Direction face : Direction.values()) {
            if (level.getBlockState(pos.relative(face)).isAir()) {
                return true;
            }
        }
        return false;
    }

    /** A one-layer band across the middle of the 64 by 11 by 24 forest structure. */
    private static final class CaveTrial {
        private final Slab slab;
        private final ServerLevel level;
        private final BoundingBox area;
        private final BlockPos origin;
        private final FossilTable table;

        CaveTrial(GameTestHelper helper) {
            level = helper.getLevel();
            var bounds = helper.getBounds();
            var center = BlockPos.containing(bounds.getCenter());
            // Two complete biome cells fit vertically, even when the floor is off the grid.
            int floor = QuartPos.toBlock(QuartPos.fromBlock((int) bounds.minY + QuartPos.MASK));
            int y = floor + QuartPos.SIZE;
            var chunk = AirSeek.area(center, y, y);
            slab = new Slab(helper, new BlockPos(chunk.minX(), floor, center.getZ() - 8));
            // The chunk can cross the short sides of the arena. Only the five middle rows
            // and their one-block shell need sealing. Keep them inside both boundaries.
            int z = Math.clamp(center.getZ(), chunk.minZ() + 3, chunk.maxZ() - 3);
            area = new BoundingBox(chunk.minX(), y, z - 2, chunk.maxX(), y, z + 2);
            origin = new BlockPos(area.minX() + 2, y, z);
            var rex = slab.entry("tyrannosaurus_rex", 100, new Band(y, y));
            table = new FossilTable(List.of(rex), Map.of(), 1);

            fillBiome(area.minX() - QuartPos.SIZE, Biomes.DESERT);
            // Seal the floor, roof and border. Only the stone we add can hold a fossil.
            var shell = area.inflatedBy(1);
            fill(new BlockPos(shell.minX(), shell.minY(), shell.minZ()),
                    new BlockPos(shell.maxX(), shell.maxY(), shell.maxZ()), Blocks.DIRT);
            fill(origin.offset(-2, 0, -2), origin.offset(2, 0, 2), Blocks.STONE);
        }

        void fillBiome(int minX, ResourceKey<Biome> biome) {
            // FillBiomeCommand rounds both ends down. Check the full four-block cells,
            // including the neighbours that a biome lookup at the edge can sample.
            int cellZ = QuartPos.toBlock(QuartPos.fromBlock(origin.getZ()));
            var from = new BlockPos(minX, slab.start.getY(), cellZ - QuartPos.SIZE);
            var to = new BlockPos(area.maxX() + QuartPos.SIZE, origin.getY() + QuartPos.MASK,
                    cellZ + QuartPos.SIZE + QuartPos.MASK);
            checkInside(from);
            checkInside(to);
            slab.fillBiome(from, to, biome);
        }

        private void checkInside(BlockPos pos) {
            slab.helper.assertTrue(slab.helper.getBounds().contains(pos.getX(), pos.getY(),
                    pos.getZ()), "Cave trial outside its structure at " + pos);
        }

        void fill(BlockPos from, BlockPos to, Block block) {
            checkInside(from);
            checkInside(to);
            for (var pos : BlockPos.betweenClosed(from, to)) {
                level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }

        void room(BlockPos center) {
            fill(center.offset(-1, -1, -2), center.offset(1, 1, 2), Blocks.STONE);
            fill(center.north(), center.south(), Blocks.AIR);
        }

        BlockPos openSkyAboveStone() {
            var bare = origin.east(2);
            fill(bare.above(), bare.atY((int) slab.helper.getBounds().maxY - 1), Blocks.AIR);
            slab.helper.assertTrue(level.getHeight(Heightmap.Types.WORLD_SURFACE, bare)
                    == bare.getY() + 1, "Expected open sky above " + bare);
            return bare;
        }

        BlockPos nearWall() {
            var wall = origin.east();
            // The only route back from the wall is through the rolled origin.
            fill(wall.north(2), wall.east().south(2), Blocks.DIRT);
            fill(wall, wall, Blocks.STONE);
            fill(wall.east().north(), wall.east().south(), Blocks.AIR);
            // A vein already touching the near wall must ignore the free wall opposite.
            fill(wall.east(2), wall.east(2), Blocks.STONE);
            return wall;
        }

        BlockPos splitWall(ResourceKey<Biome> neighbor) {
            fillBiome(area.maxX() - QuartPos.MASK, neighbor);
            // Biome lookup blurs the border. Find the actual pair of adjacent wall blocks.
            var desert = origin;
            while (desert.getX() < area.maxX()
                    && BiomeGroup.of(level.getBiome(desert.east())) == BiomeGroup.DESERT) {
                desert = desert.east();
            }
            slab.helper.assertTrue(area.isInside(desert.east())
                            && BiomeGroup.of(level.getBiome(desert)) == BiomeGroup.DESERT,
                    "Expected a biome border at " + desert);
            fill(desert, desert.east(), Blocks.STONE);
            fill(desert.north(), desert.east().north(), Blocks.AIR);
            return desert;
        }

        Set<BlockPos> placeAmber(int seed, double chance) {
            slab.random.setSeed(seed);
            var layers = new Band(area.minY(), area.maxY());
            slab.helper.assertTrue(FeatureInit.AMBER_ORE.get().tryVein(level, slab.random,
                    origin, DepthBand.JURASSIC, layers, chance),
                    "Expected amber for seed " + seed + " at chance " + chance);
            return collectAmber();
        }

        /** Checks each landing, including the room's floor and roof, then restores the stone. */
        Set<BlockPos> collectAmber() {
            var amber = new HashSet<BlockPos>();
            var shell = area.inflatedBy(1);
            for (var pos : BlockPos.betweenClosed(shell.minX(), shell.minY(), shell.minZ(),
                    shell.maxX(), shell.maxY(), shell.maxZ())) {
                var state = level.getBlockState(pos);
                if (state.getBlock() instanceof AmberOreBlock) {
                    slab.helper.assertTrue(area.isInside(pos)
                                    && state.getValue(AmberOreBlock.DEPTH_BAND)
                                            == DepthBand.JURASSIC
                                    && state.getValue(AmberOreBlock.BIOME_GROUP)
                                            == BiomeGroup.of(level.getBiome(pos)),
                            "Wrong amber layer or biome at " + pos + " for " + state);
                    amber.add(pos.immutable());
                    level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            slab.helper.assertTrue(!amber.isEmpty(), "No amber in the band");
            return Set.copyOf(amber);
        }

        /** Captures the whole vein and restores its stone before replaying the same seed. */
        Map<BlockPos, BlockState> place(FossilForm form, int seed, double chance) {
            slab.random.setSeed(seed);
            slab.helper.assertTrue(FeatureInit.FOSSIL_FEATURE.get().tryVein(level, slab.random,
                    origin, BiomeGroup.DESERT, table, new FossilConfiguration(form, 0), chance),
                    "Expected a vein for seed " + seed + " at chance " + chance);
            var fossils = new HashMap<BlockPos, BlockState>();
            for (var pos : BlockPos.betweenClosed(area.minX(), area.minY(), area.minZ(),
                    area.maxX(), area.maxY(), area.maxZ())) {
                var state = level.getBlockState(pos);
                if (state.getBlock() instanceof FossilBlock) {
                    fossils.put(pos.immutable(), state);
                    level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            slab.helper.assertTrue(!fossils.isEmpty(), "No fossils in the band for seed " + seed);
            return Map.copyOf(fossils);
        }
    }

    /** Checks that even a cave twelve blocks from the vein gets a fossil on its wall. */
    public static void aVeinMovesToACaveAtTheFarSideOfItsChunk(GameTestHelper helper) {
        var trial = new CaveTrial(helper);
        var room = trial.origin.east(12);
        trial.room(room);
        var moved = trial.place(FossilForm.SINGLE_ORE, 0, 1.0);
        helper.assertTrue(moved.containsKey(room.west()), "Missed the far wall " + moved);
        helper.succeed();
    }

    /** Checks that a room three blocks into the next chunk leaves the vein unchanged. */
    public static void aVeinWithNoCaveInItsChunkStaysBuried(GameTestHelper helper) {
        var trial = new CaveTrial(helper);
        trial.room(trial.origin.west(5));
        var stayed = trial.place(FossilForm.SMALL_CLUSTER, 0, NO_EXPOSED_VEIN);
        var moved = trial.place(FossilForm.SMALL_CLUSTER, 0, 1.0);
        helper.assertTrue(moved.equals(stayed), "The vein changed from " + stayed + " to " + moved);
        helper.succeed();
    }

    /** Checks a nearby bare stone column both with and without a farther roofed room. */
    public static void aVeinIgnoresOpenSkyStoneAndTakesTheCave(GameTestHelper helper) {
        var trial = new CaveTrial(helper);
        trial.openSkyAboveStone();
        var room = trial.origin.east(12);
        trial.room(room);
        var moved = trial.place(FossilForm.SINGLE_ORE, 0, 1.0);
        helper.assertTrue(moved.containsKey(room.west()), "Missed the roofed room " + moved);

        trial.fill(room.north(), room.south(), Blocks.STONE);
        var stayed = trial.place(FossilForm.SINGLE_ORE, 0, NO_EXPOSED_VEIN);
        helper.assertTrue(trial.place(FossilForm.SINGLE_ORE, 0, 1.0).equals(stayed),
                "The vein moved to bare stone under the sky");
        helper.succeed();
    }

    /** Checks that a skeleton too big for a pocket keeps the rest of its blocks at home. */
    public static void aMovedVeinKeepsItsBlockCount(GameTestHelper helper) {
        var trial = new CaveTrial(helper);
        var pocket = trial.origin.east(12);
        trial.fill(pocket.west(), pocket.east(), Blocks.STONE);
        trial.fill(pocket, pocket, Blocks.AIR);
        boolean overflow = false;
        for (int seed = 0; seed < 20; seed++) {
            var stayed = trial.place(FossilForm.SKELETON_CLUSTER, seed, NO_EXPOSED_VEIN);
            var moved = trial.place(FossilForm.SKELETON_CLUSTER, seed, 1.0);
            overflow |= stayed.size() > 2;
            helper.assertTrue(moved.size() == stayed.size()
                            && moved.get(pocket.west()) == stayed.get(trial.origin),
                    "Lost a block or missed the pocket for seed " + seed + " " + moved);
            for (var pos : stayed.keySet()) {
                if (!pos.equals(trial.origin)) {
                    helper.assertTrue(moved.get(pos) == stayed.get(pos),
                            "Changed fallback block at " + pos + " for seed " + seed);
                }
            }
        }
        helper.assertTrue(overflow, "No skeleton exceeded the pocket's capacity");
        helper.succeed();
    }

    /** Checks growth back towards the rolled blocks and leaves already visible veins alone. */
    public static void aMovedVeinNeverTakesItsOwnRolledPlaces(GameTestHelper helper) {
        var trial = new CaveTrial(helper);
        var wall = trial.nearWall();
        boolean reachedOrigin = false;
        boolean alreadyVisible = false;
        for (int seed = 0; seed < 20; seed++) {
            var stayed = trial.place(FossilForm.SKELETON_CLUSTER, seed, NO_EXPOSED_VEIN);
            var moved = trial.place(FossilForm.SKELETON_CLUSTER, seed, 1.0);
            helper.assertTrue(moved.size() == stayed.size(), "Changed count for seed " + seed);
            if (stayed.containsKey(wall)) {
                alreadyVisible = true;
                helper.assertTrue(moved.equals(stayed), "Moved a visible vein for seed " + seed);
            } else {
                reachedOrigin |= stayed.size() > 1;
                helper.assertTrue(moved.containsKey(wall) && !moved.containsKey(trial.origin),
                        "Missed the wall or grew through the rolled origin for seed " + seed);
            }
        }
        helper.assertTrue(reachedOrigin && alreadyVisible,
                "Expected both buried and visible veins");
        helper.succeed();
    }

    /** Checks that growth stops before an unlisted part of the same cave wall. */
    public static void aPlaceTheSpeciesCannotUseIsNeverTaken(GameTestHelper helper) {
        var trial = new CaveTrial(helper);
        var desert = trial.splitWall(Biomes.BADLANDS);
        var badlands = desert.east();
        helper.assertTrue(BiomeGroup.of(trial.level.getBiome(badlands)) == BiomeGroup.BADLANDS,
                "Expected a desert and badlands wall at " + desert);

        boolean hasSecondBlock = false;
        for (int seed = 0; seed < 20; seed++) {
            var stayed = trial.place(FossilForm.SKELETON_CLUSTER, seed, NO_EXPOSED_VEIN);
            var moved = trial.place(FossilForm.SKELETON_CLUSTER, seed, 1.0);
            hasSecondBlock |= stayed.size() > 1;
            helper.assertTrue(moved.containsKey(desert) && !moved.containsKey(badlands)
                            && moved.size() == stayed.size(),
                    "Lost a block or crossed the biome border for seed " + seed + " " + moved);
        }
        helper.assertTrue(hasSecondBlock, "No vein tried to grow along the wall");
        helper.succeed();
    }

    /** Checks missing-piece weight and a set with no available piece. */
    public static void aPieceWithoutABlockStaysStone(GameTestHelper helper) {
        var slab = new Slab(helper);
        var missing = new FossilSet.Entry("tooth_without_sprite", 50, 1);
        var entry = slab.entry("tyrannosaurus_rex", 100);
        var mixed = new FossilSet(List.of(new FossilSet.Entry("ribcage", 50, 1), missing));
        var diagnostics = new ArrayList<String>();
        var record = SpeciesRegistry.get(EntityInit.TYRANNOSAURUS_REX.get());
        var loaded = FossilTable.build(List.of(record), Map.of(entry.species(), mixed),
                Map.of(), ignored -> 1, diagnostics::add);
        helper.assertTrue(diagnostics.size() == 1
                        && diagnostics.getFirst().contains(missing.piece())
                        && diagnostics.getFirst().contains(entry.species().toString()),
                "Expected one set/piece warning, got " + diagnostics);
        helper.assertTrue(loaded.species().getFirst().set().totalWeight() == 100,
                "Missing piece lost its weight at table build time");

        var origin = slab.center();
        var level = helper.getLevel();
        // Replay the same vein with the tail made unavailable. Only tail slots should stay stone.
        var complete = new FossilSet(List.of(mixed.pieces().getFirst(),
                new FossilSet.Entry("tail", 50, 1)));
        slab.random.setSeed(182);
        slab.place(FossilForm.SMALL_CLUSTER, origin, BiomeGroup.DESERT, withSet(entry, complete));
        var tails = new ArrayList<BlockPos>();
        var ribs = new ArrayList<BlockPos>();
        for (var pos : slab.positions()) {
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof FossilBlock block) {
                var slots = state.getValue(block.piece()) == FossilPiece.TAIL ? tails : ribs;
                slots.add(pos.immutable());
            }
        }
        helper.assertTrue(!tails.isEmpty() && ribs.size() >= 2, "Expected a gap and two fossils");
        slab.fill(Blocks.STONE);
        slab.random.setSeed(182);
        slab.place(FossilForm.SMALL_CLUSTER, origin, BiomeGroup.DESERT, withSet(entry, mixed));
        for (var pos : tails) {
            helper.assertTrue(level.getBlockState(pos).is(Blocks.STONE),
                    "Missing piece replaced stone at " + pos);
        }
        for (var pos : ribs) {
            var state = level.getBlockState(pos);
            helper.assertTrue(state.getBlock() instanceof FossilBlock block
                            && block.species().equals(entry.species())
                            && state.getValue(block.piece()) == FossilPiece.RIBCAGE,
                    "Expected a T. rex ribcage at " + pos);
        }
        slab.fill(Blocks.STONE);
        var absent = withSet(entry, new FossilSet(List.of(missing)));
        for (FossilForm form : FossilForm.values()) {
            slab.place(form, origin, BiomeGroup.DESERT, absent);
        }
        helper.assertTrue(slab.fossils().isEmpty(), "All-missing set placed an ore");
        helper.succeed();
    }

    private static FossilTable withSet(FossilTable.Entry entry, FossilSet set) {
        return new FossilTable(List.of(new FossilTable.Entry(entry.species(), entry.period(),
                entry.depth(), 1, entry.biomePercent(), set, 0)), Map.of(), 1);
    }

    /** Checks the range of qualities in twenty multi-block clusters. */
    public static void veinBlocksStayNearTheBaseQuality(GameTestHelper helper) {
        var slab = new Slab(helper);
        var table = slab.table(100);
        int veins = 0;
        for (int i = 0; i < 1000 && veins < 20; i++) {
            slab.fill(Blocks.STONE);
            slab.place(FossilForm.SMALL_CLUSTER, slab.center(), BiomeGroup.DESERT, table);
            var fossils = slab.fossils();
            if (fossils.size() < 2) {
                continue;
            }
            int min = Integer.MAX_VALUE;
            int max = Integer.MIN_VALUE;
            for (var state : fossils) {
                int rank = state.getValue(FossilBlock.QUALITY).getValue();
                min = Math.min(min, rank);
                max = Math.max(max, rank);
            }
            helper.assertTrue(max - min <= 2, "Qualities differ by more than two tiers");
            veins++;
        }
        helper.assertTrue(veins == 20, "Expected twenty multi-block veins");
        helper.succeed();
    }

    /** Checks the shipped T. rex anatomy across fifty fresh skeleton clusters. */
    public static void aSkeletonClusterHoldsOneAnimal(GameTestHelper helper) {
        var slab = new Slab(helper);
        var table = slab.table(100);
        for (int i = 0; i < 50; i++) {
            slab.fill(Blocks.STONE);
            slab.place(FossilForm.SKELETON_CLUSTER, slab.center(), BiomeGroup.DESERT, table);
            var counts = new HashMap<String, Integer>();
            for (var state : slab.fossils()) {
                var block = (FossilBlock) state.getBlock();
                counts.merge(state.getValue(block.piece()).getSerializedName(), 1, Integer::sum);
            }
            helper.assertTrue(!counts.isEmpty(), "Empty skeleton");
            int extra = 0;
            for (var piece : table.species().getFirst().set().pieces()) {
                extra += Math.max(0, counts.getOrDefault(piece.piece(), 0) - piece.quantityMax());
            }
            helper.assertTrue(extra <= 1, "Too many pieces in one skeleton: " + counts);
        }
        helper.succeed();
    }

    /** Checks rows of air, dirt and stone, alternate hosts and the saved biome group. */
    public static void aVeinWritesOnlyHostStone(GameTestHelper helper) {
        var slab = new Slab(helper, Biomes.RIVER);
        var entry = slab.entry("tyrannosaurus_rex", 100);
        var table = new FossilTable(List.of(new FossilTable.Entry(entry.species(), entry.period(),
                entry.depth(), 1, new Object2IntArrayMap<>(Map.of(BiomeGroup.RIVER, 100)),
                entry.set(), 0)), Map.of(), 1);
        var level = helper.getLevel();
        for (FossilBase base : FossilBase.values()) {
            slab.fill(base.getBlock());
            for (var pos : slab.positions()) {
                Block host = base == FossilBase.STONE ? switch (Math.floorMod(pos.getZ(), 3)) {
                    case 0 -> Blocks.AIR;
                    case 1 -> Blocks.DIRT;
                    default -> Blocks.STONE;
                } : base.getBlock();
                level.setBlock(pos, host.defaultBlockState(), Block.UPDATE_CLIENTS);
                slab.place(FossilForm.SINGLE_ORE, pos, BiomeGroup.RIVER, table);
                BlockState state = level.getBlockState(pos);
                if (host == base.getBlock()) {
                    helper.assertTrue(state.is(FossilBlocks.fossil(entry.species(), base))
                                    && state.getValue(FossilBlock.BIOME_GROUP) == BiomeGroup.RIVER,
                            "Wrong fossil host or biome at " + pos);
                } else {
                    helper.assertTrue(state.is(host), "Changed a non-host at " + pos);
                }
            }
        }
        helper.succeed();
    }

    /** Checks that a vein places nothing outside its species' depth band. */
    public static void aVeinStaysInsideItsSpeciesDepthBand(GameTestHelper helper) {
        var slab = new Slab(helper);
        var entry = slab.entry("tyrannosaurus_rex", 100);
        var band = new Band(slab.start.getY() - 2, slab.start.getY() - 1);
        var table = new FossilTable(List.of(new FossilTable.Entry(entry.species(), entry.period(),
                band, 1, entry.biomePercent(), entry.set(), 0)), Map.of(), 1);
        for (int i = 0; i < 200; i++) {
            slab.place(FossilForm.SINGLE_ORE, slab.position(i), BiomeGroup.DESERT, table);
        }
        helper.assertTrue(slab.fossils().isEmpty(), "Found ore outside its species' depth");
        var origin = slab.center();
        var edge = slab.entry("tyrannosaurus_rex", 100, new Band(slab.start.getY(), origin.getY()));
        var edgeTable = new FossilTable(List.of(edge), Map.of(), 1);
        for (int i = 0; i < 20; i++) {
            helper.getLevel().setBlock(origin, Blocks.STONE.defaultBlockState(),
                    Block.UPDATE_CLIENTS);
            helper.assertTrue(slab.place(FossilForm.SMALL_CLUSTER, origin, BiomeGroup.DESERT,
                    edgeTable), "Expected ore at the top of the band's inclusive range");
        }
        for (var pos : slab.positions()) {
            if (pos.getY() > origin.getY()) {
                helper.assertTrue(helper.getLevel().getBlockState(pos).is(Blocks.STONE),
                        "Vein crossed its species' upper depth at " + pos);
            }
        }
        helper.succeed();
    }

    /** Checks each host-specific amber state and both origin properties. */
    public static void amberOreStoresDepthBandAndBiomeGroup(GameTestHelper helper) {
        var slab = new Slab(helper, Biomes.RIVER);
        var level = helper.getLevel();
        for (FossilBase base : FossilBase.values()) {
            slab.fill(base.getBlock());
            boolean placed = false;
            for (int i = 0; i < 200 && !placed; i++) {
                placed = FeatureInit.AMBER_ORE.get().tryVein(level, slab.random, slab.center(),
                        DepthBand.JURASSIC);
            }
            int count = 0;
            for (var pos : slab.positions()) {
                var state = level.getBlockState(pos);
                if (!state.is(base.getBlock())) {
                    helper.assertTrue(state.is(FossilBlocks.amber(base))
                                    && state.getValue(AmberOreBlock.DEPTH_BAND)
                                            == DepthBand.JURASSIC
                                    && state.getValue(AmberOreBlock.BIOME_GROUP)
                                            == BiomeGroup.RIVER,
                            "Wrong amber state at " + pos);
                    count++;
                }
            }
            helper.assertTrue(count > 0, "Expected amber in " + base);
        }
        checkAmberBoundary(helper, slab, Biomes.DESERT);
        checkAmberBoundary(helper, slab, Biomes.THE_VOID);
        helper.succeed();
    }

    private static void checkAmberBoundary(GameTestHelper helper, Slab slab,
                                          ResourceKey<Biome> neighbor) {
        var level = helper.getLevel();
        slab.fillBiome(slab.start.offset(8, 0, 0), slab.start.offset(15, 7, 15), neighbor);
        slab.fill(Blocks.STONE);
        slab.random.setSeed(0);
        for (var pos : slab.positions()) {
            if (BiomeGroup.of(level.getBiome(pos)) == BiomeGroup.RIVER) {
                FeatureInit.AMBER_ORE.get().tryVein(level, slab.random, pos, DepthBand.JURASSIC);
            }
        }
        int crossed = 0;
        for (var pos : slab.positions()) {
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof AmberOreBlock) {
                var group = BiomeGroup.of(level.getBiome(pos));
                helper.assertTrue(state.getValue(AmberOreBlock.BIOME_GROUP) == group,
                        "Wrong amber biome at " + pos + ", expected " + group);
                if (group == BiomeGroup.DESERT) {
                    crossed++;
                }
            }
        }
        helper.assertTrue(neighbor != Biomes.DESERT || crossed > 0,
                "Expected a river vein to reach the desert");
    }

    /** Checks a move to a badlands room from desert stone with the same feature rolls. */
    public static void anAmberVeinMovesToACaveInItsChunk(GameTestHelper helper) {
        var trial = new CaveTrial(helper);
        var room = trial.origin.east(12);
        trial.fillBiome(trial.area.minX() + 2 * QuartPos.SIZE, Biomes.BADLANDS);
        trial.room(room);
        helper.assertTrue(BiomeGroup.of(trial.level.getBiome(trial.origin)) == BiomeGroup.DESERT
                        && BiomeGroup.of(trial.level.getBiome(room.west())) == BiomeGroup.BADLANDS,
                "Expected a desert origin and a badlands wall");
        for (int seed = 0; seed < 20; seed++) {
            var stayed = trial.placeAmber(seed, NO_EXPOSED_VEIN);
            long nextRoll = trial.slab.random.nextLong();
            var moved = trial.placeAmber(seed, 1.0);
            helper.assertTrue(moved.contains(room.west()) && moved.size() == stayed.size(),
                    "Missed the wall or lost amber for seed " + seed + " " + moved);
            helper.assertTrue(trial.slab.random.nextLong() == nextRoll,
                    "Moving amber changed the feature random for seed " + seed);
        }
        helper.succeed();
    }

    /** Checks that a room in the next chunk leaves the amber vein buried. */
    public static void anAmberVeinWithNoCaveInItsChunkStaysBuried(GameTestHelper helper) {
        var trial = new CaveTrial(helper);
        trial.room(trial.origin.west(5));
        var stayed = trial.placeAmber(0, NO_EXPOSED_VEIN);
        helper.assertTrue(trial.placeAmber(0, 1.0).equals(stayed),
                "Amber moved to a cave outside its chunk");
        var room = trial.origin.east(12);
        trial.room(room);
        helper.assertTrue(trial.placeAmber(0, 1.0).contains(room.west()),
                "Amber missed the farther cave inside its chunk");
        helper.succeed();
    }

    /** Checks that bare stone under open sky cannot draw a buried amber vein. */
    public static void anAmberVeinIgnoresOpenSkyStone(GameTestHelper helper) {
        var trial = new CaveTrial(helper);
        var bare = trial.openSkyAboveStone();
        var stayed = trial.placeAmber(0, NO_EXPOSED_VEIN);
        helper.assertTrue(trial.placeAmber(0, 1.0).equals(stayed),
                "Amber moved to bare stone under the sky");
        trial.fill(bare.above(2), bare.above(2), Blocks.STONE);
        helper.assertTrue(trial.placeAmber(0, 1.0).contains(bare),
                "Amber ignored the same stone after the air above it gained a roof");
        helper.succeed();
    }

    /** Checks that a single free wall block leaves every other block at its own place. */
    public static void aMovedAmberVeinNeverTakesItsOwnPlaces(GameTestHelper helper) {
        var trial = new CaveTrial(helper);
        var wall = trial.nearWall();
        boolean overflow = false;
        boolean visible = false;
        for (int seed = 0; seed < 20; seed++) {
            var stayed = trial.placeAmber(seed, NO_EXPOSED_VEIN);
            var moved = trial.placeAmber(seed, 1.0);
            if (stayed.contains(wall)) {
                visible = true;
                helper.assertTrue(moved.equals(stayed), "Moved visible amber for seed " + seed);
            } else {
                overflow |= stayed.size() > 1;
                var expected = new HashSet<>(stayed);
                expected.remove(trial.origin);
                expected.add(wall);
                helper.assertTrue(moved.equals(expected),
                        "Expected " + expected + " for seed " + seed + ", got " + moved);
            }
        }
        helper.assertTrue(overflow && visible, "Expected both overflow and an exposed amber vein");
        helper.succeed();
    }

    /** Checks that an amber vein stops at the boundary with an excluded biome. */
    public static void anAmberPlaceWithNoBiomeGroupIsNeverTaken(GameTestHelper helper) {
        var trial = new CaveTrial(helper);
        var desert = trial.splitWall(Biomes.THE_VOID);
        var excluded = desert.east();
        helper.assertTrue(BiomeGroup.of(trial.level.getBiome(excluded)) == null,
                "Expected no fossil group at " + excluded);
        boolean hasSecondBlock = false;
        for (int seed = 0; seed < 20; seed++) {
            var stayed = trial.placeAmber(seed, NO_EXPOSED_VEIN);
            var moved = trial.placeAmber(seed, 1.0);
            hasSecondBlock |= stayed.size() > 1;
            helper.assertTrue(moved.contains(desert) && !moved.contains(excluded)
                            && moved.size() == stayed.size(),
                    "Lost amber or crossed the biome border for seed " + seed + " " + moved);
        }
        helper.assertTrue(hasSecondBlock, "No amber vein tried to grow along the wall");
        trial.fill(desert.north(), desert.north(), Blocks.DIRT);
        helper.assertTrue(trial.placeAmber(0, 1.0).equals(trial.placeAmber(0, NO_EXPOSED_VEIN)),
                "Amber started on a wall with no fossil group");
        helper.succeed();
    }

    /** Checks chance zero against the original fixed-band entry beside a suitable room. */
    public static void anAmberVeinAtTheChanceZeroNeverMoves(GameTestHelper helper) {
        var trial = new CaveTrial(helper);
        var room = trial.origin.east(12);
        trial.room(room);
        trial.slab.random.setSeed(0);
        helper.assertTrue(FeatureInit.AMBER_ORE.get().tryVein(trial.level, trial.slab.random,
                trial.origin, DepthBand.JURASSIC), "Expected amber at its original place");
        var original = trial.collectAmber();
        helper.assertTrue(original.contains(trial.origin)
                        && trial.placeAmber(0, NO_EXPOSED_VEIN).equals(original),
                "Amber moved with the exposure chance at zero");
        helper.assertTrue(trial.placeAmber(0, 1.0).contains(room.west()),
                "Expected a suitable wall with the exposure chance at one");
        helper.succeed();
    }

    private static void checkPlainFossil(GameTestHelper helper, ItemStack stack) {
        var name = Component.translatable("item.projectnublar.fossil_plain");
        var lines = stack.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null,
                TooltipFlag.NORMAL);
        helper.assertTrue(stack.getHoverName().equals(name) && lines.size() == 1
                        && lines.getFirst().getString().equals(name.getString()),
                "Expected only the plain fossil name, got " + lines);
    }

    private static BlockState rexOre(FossilPiece piece, Quality quality) {
        return FossilBlocks.state(EntityInit.TYRANNOSAURUS_REX.getId(), FossilBase.STONE,
                piece.getSerializedName(), quality, BiomeGroup.DESERT);
    }

    private static BlockState velociraptorOre() {
        return FossilBlocks.state(EntityInit.VELOCIRAPTOR.getId(), FossilBase.STONE,
                FossilPiece.VELOCIRAPTOR_SKULL.getSerializedName(), Quality.PRISTINE,
                BiomeGroup.BADLANDS);
    }

    private static BlockState caveFossilOre() {
        return FossilBlocks.state(EntityInit.VELOCIRAPTOR.getId(), FossilBase.STONE,
                FossilPiece.VELOCIRAPTOR_SKULL.getSerializedName(), Quality.PRISTINE,
                BiomeGroup.CAVES);
    }

    private static BlockState amberOre(BiomeGroup group) {
        return FossilBlocks.amber(FossilBase.STONE).defaultBlockState()
                .setValue(AmberOreBlock.DEPTH_BAND, DepthBand.JURASSIC)
                .setValue(AmberOreBlock.BIOME_GROUP, group);
    }

    private static ItemStack mineFossil(GameTestHelper helper, BlockState ore, ItemStack pick) {
        return mineAt(helper, ore, helper.absolutePos(BlockPos.ZERO), pick);
    }

    private static ItemStack mineAt(
            GameTestHelper helper, BlockState ore, BlockPos pos, ItemStack pick) {
        var drops = Block.getDrops(ore, helper.getLevel(), pos, null, null, pick);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().getCount() == 1,
                "Expected exactly one drop, got " + drops);
        return drops.getFirst();
    }

    private static ItemStack mineAmber(GameTestHelper helper, ItemStack pick) {
        return mineAt(helper, amberOre(BiomeGroup.RIVER), helper.absolutePos(BlockPos.ZERO), pick);
    }

    private static void assertPigment(GameTestHelper helper, Registry<Biome> biomes,
                                      @Nullable PigmentClass expected, String... names) {
        for (String name : names) {
            Identifier id = Identifier.withDefaultNamespace(name);
            var biome = biomes.get(id).orElseThrow(
                    () -> new IllegalStateException("Missing biome " + id));
            PigmentClass actual = PigmentBiomes.classOf(biome);
            helper.assertTrue(actual == expected,
                    name + ": expected " + expected + ", got " + actual);
            helper.assertTrue(
                    actual == PigmentBiomes.classOfId(helper.getLevel().registryAccess(), id),
                    name + ": another class by its id");
        }
    }

    private static void assertGroup(GameTestHelper helper, Registry<Biome> biomes,
                                    @Nullable BiomeGroup expected, String... names) {
        for (String name : names) {
            Identifier id = Identifier.withDefaultNamespace(name);
            var biome = biomes.get(id).orElseThrow(
                    () -> new IllegalStateException("Missing biome " + id));
            BiomeGroup actual = BiomeGroup.of(biome);
            helper.assertTrue(actual == expected,
                    name + ": expected " + expected + ", got " + actual);
        }
    }
}
