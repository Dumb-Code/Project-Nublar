package net.dumbcode.projectnublar.gametest.machine;

import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PX;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.MID_PY;
import static net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures.RIGHT_PX;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.standAt;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachineNetworks;
import net.dumbcode.projectnublar.network.c2s.BasePickPayload;
import net.dumbcode.projectnublar.network.c2s.ColourButtonPayload;
import net.dumbcode.projectnublar.network.c2s.DeckPlacePayload;
import net.dumbcode.projectnublar.network.c2s.MoveIncubatorEggPacket;
import net.dumbcode.projectnublar.network.c2s.PlaceIncubatorEggPacket;
import net.dumbcode.projectnublar.network.c2s.SaveColourPresetPacket;
import net.dumbcode.projectnublar.network.c2s.SwitchMachineTabPayload;
import net.dumbcode.projectnublar.network.c2s.UpdateEditInfoPacket;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.dumbcode.projectnublar.network.s2c.ColourTrialPayload;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import org.jetbrains.annotations.Nullable;

/**
 * Server-thread tests of the registered client messages. The gene test register supplies the
 * handlers and the gene fixtures so the machine tests need no dependency on either package.
 */
public final class PacketGateGameTests {
    private static final BlockPos MASTER = new BlockPos(5, 1, 5);
    private static final BlockPos LINKED = MASTER.east(4);
    private static final BlockPos OTHER = MASTER.south(4);
    private static final Set<Type<?>> WITHOUT_A_MENU =
            Set.of(VehicleStatePayload.TYPE, VehicleActionPayload.TYPE, DeckPlacePayload.TYPE);
    private final Map<Type<?>, BiConsumer<?, ServerPlayer>> handlers;
    private final Consumer<SequencerBlockEntity> insertDrive;
    private final BiFunction<BlockPos, Integer, UpdateEditInfoPacket> edit;
    private final BiFunction<Integer, Integer, SaveColourPresetPacket> preset;
    private final BiFunction<Integer, EntityType<?>, ColourButtonPayload> natural;

    /**
     * Takes each serverbound entry's handler under its own type, a drive with the colour gene, the
     * two valid Edit tab requests for that drive, and a press of Natural by its menu id and
     * dinosaur.
     */
    public PacketGateGameTests(
            Map<Type<?>, BiConsumer<?, ServerPlayer>> handlers,
            Consumer<SequencerBlockEntity> insertDrive,
            BiFunction<BlockPos, Integer, UpdateEditInfoPacket> edit,
            BiFunction<Integer, Integer, SaveColourPresetPacket> preset,
            BiFunction<Integer, EntityType<?>, ColourButtonPayload> natural) {
        this.handlers = Map.copyOf(handlers);
        this.insertDrive = Objects.requireNonNull(insertDrive);
        this.edit = Objects.requireNonNull(edit);
        this.preset = Objects.requireNonNull(preset);
        this.natural = Objects.requireNonNull(natural);
    }

    /**
     * Checks that each registered payload has a test with a successful request. The vehicle and
     * deck messages use no menu; the vehicle tests check their senders.
     */
    public void everyClientPacketHasAnEntry(GameTestHelper helper) {
        Map<Type<?>, Consumer<GameTestHelper>> tests =
                Map.of(
                        UpdateEditInfoPacket.TYPE, this::onlyAnOpenSequencerAcceptsAnEdit,
                        SaveColourPresetPacket.TYPE, this::onlyAnOpenSequencerSavesAPreset,
                        BasePickPayload.TYPE, this::onlyAnOpenSequencerTakesABase,
                        ColourButtonPayload.TYPE, this::onlyAnOpenSequencerAnswersAColourButton,
                        PlaceIncubatorEggPacket.TYPE, this::onlyAnOpenIncubatorTakesAnEgg,
                        MoveIncubatorEggPacket.TYPE, this::onlyAnOpenIncubatorMovesAnEgg,
                        SwitchMachineTabPayload.TYPE, this::onlyAValidMenuCanSwitchMachines);
        var tested = new HashSet<Type<?>>(tests.keySet());
        tested.addAll(WITHOUT_A_MENU);
        helper.assertValueEqual(tested, handlers.keySet(), "tested client packets");
        helper.succeed();
    }

    /** Checks the position and the version of an edit that sets the first genome. */
    public void onlyAnOpenSequencerAcceptsAnEdit(GameTestHelper helper) {
        var machine = sequencer(helper, MASTER);
        var linked = sequencer(helper, LINKED);
        var lab = new Lab(helper, machine, linked);
        lab.check(
                id -> edit.apply(machine.getBlockPos(), machine.viewVersion()),
                sender -> lab.checkGenome(),
                sender -> {
                    lab.refuse(
                            sender,
                            "another Sequencer",
                            edit.apply(linked.getBlockPos(), machine.viewVersion()));
                    lab.refuse(
                            sender,
                            "no machine",
                            edit.apply(machine.getBlockPos().above(5), machine.viewVersion()));
                    lab.refuse(
                            sender,
                            "old view",
                            edit.apply(machine.getBlockPos(), machine.viewVersion() - 1));
                });
    }

    /** Checks that the preset reaches the drive only with the current menu and view. */
    public void onlyAnOpenSequencerSavesAPreset(GameTestHelper helper) {
        var machine = sequencer(helper, MASTER);
        SequencerMachine.rigEditData(machine);
        var drive = machine.getItem(SequencerMachine.SLOT_STORAGE).copy();
        var lab = new Lab(helper, machine, IncubatorFixtures.place(helper, LINKED));
        lab.check(
                id -> preset.apply(id, machine.viewVersion()),
                sender ->
                        helper.assertFalse(
                                ItemStack.matches(
                                        drive, machine.getItem(SequencerMachine.SLOT_STORAGE)),
                                "no saved preset"),
                sender ->
                        lab.refuse(
                                sender,
                                "old view",
                                preset.apply(
                                        sender.containerMenu.containerId,
                                        machine.viewVersion() - 1)));
    }

    /** Checks that a pick can set the first base only on the Sequencer in the open menu. */
    public void onlyAnOpenSequencerTakesABase(GameTestHelper helper) {
        var machine = sequencer(helper, MASTER);
        var linked = sequencer(helper, LINKED);
        var lab = new Lab(helper, machine, linked);
        lab.check(
                id -> pick(machine, machine.getBlockPos()),
                sender -> lab.checkGenome(),
                sender -> {
                    lab.refuse(sender, "another Sequencer", pick(machine, linked.getBlockPos()));
                    lab.refuse(sender, "no machine", pick(machine, machine.getBlockPos().above(5)));
                });
    }

    /**
     * Checks that a press of Natural gets a colour try only through the current menu, and only for
     * the dinosaur that the drive can make. A press changes no machine, so the tries that the
     * sender gets show what the server did.
     */
    public void onlyAnOpenSequencerAnswersAColourButton(GameTestHelper helper) {
        var machine = sequencer(helper, MASTER);
        var lab = new Lab(helper, machine, sequencer(helper, LINKED));
        lab.check(
                id -> natural.apply(id, EntityInit.TYRANNOSAURUS_REX.get()),
                sender -> helper.assertValueEqual(colourTries(sender), 1L, "colour tries"),
                sender ->
                        lab.refuse(
                                sender,
                                "a dinosaur that is not on the drive",
                                natural.apply(
                                        sender.containerMenu.containerId,
                                        EntityInit.VELOCIRAPTOR.get())));
    }

    /** Returns how many colour tries the server sent the player. */
    private static long colourTries(ServerPlayer player) {
        var connection = (MachineFrameworkGameTests.RecordingPacketListener) player.connection;
        return connection.sent().stream()
                .filter(packet ->
                        packet instanceof ClientboundCustomPayloadPacket custom
                                && custom.payload() instanceof ColourTrialPayload)
                .count();
    }

    private SequencerBlockEntity sequencer(GameTestHelper helper, BlockPos pos) {
        var machine = SequencerGameTests.placeAssembled(helper, pos);
        insertDrive.accept(machine);
        return machine;
    }

    private static BasePickPayload pick(SequencerBlockEntity machine, BlockPos pos) {
        return new BasePickPayload(
                pos, Optional.of(EntityInit.TYRANNOSAURUS_REX.get()), false, machine.viewVersion());
    }

    /** Checks both the cursor and the bed, including each coordinate outside the bed. */
    public void onlyAnOpenIncubatorTakesAnEgg(GameTestHelper helper) {
        var machine = IncubatorFixtures.place(helper, MASTER);
        var lab = new Lab(helper, machine, SequencerGameTests.placeAssembled(helper, LINKED));
        lab.check(
                id -> new PlaceIncubatorEggPacket(id, MID_PX, MID_PY),
                sender -> {
                    helper.assertTrue(sender.containerMenu.getCarried().isEmpty(), "egg on cursor");
                    helper.assertTrue(
                            ItemStack.matches(machine.getItem(0), IncubatorFixtures.rexEgg()),
                            "wrong egg on the bed");
                },
                sender -> {
                    int id = sender.containerMenu.containerId;
                    lab.refuse(sender, "outside x", new PlaceIncubatorEggPacket(id, -1, MID_PY));
                    lab.refuse(sender, "outside y", new PlaceIncubatorEggPacket(id, MID_PX, -1));
                });
    }

    /** Checks the egg's place, number and new coordinates on a bed with one egg. */
    public void onlyAnOpenIncubatorMovesAnEgg(GameTestHelper helper) {
        var machine = IncubatorFixtures.place(helper, MASTER);
        machine.definition().rig().accept(machine);
        var egg = machine.getItem(0).copy();
        helper.assertFalse(egg.isEmpty(), "no egg to move");
        var lab = new Lab(helper, machine, SequencerGameTests.placeAssembled(helper, LINKED));
        lab.check(
                id -> new MoveIncubatorEggPacket(id, 0, machine.eggNumber(0), RIGHT_PX, MID_PY),
                sender -> {
                    var spot = machine.eggSpot(0);
                    helper.assertTrue(
                            spot != null
                                    && Math.abs(spot.x() - 18.592_2F) < 0.001F
                                    && Math.abs(spot.z()) < 0.001F,
                            "egg did not move to the right");
                    helper.assertTrue(ItemStack.matches(machine.getItem(0), egg), "egg changed");
                },
                sender -> {
                    int id = sender.containerMenu.containerId;
                    int number = machine.eggNumber(0);
                    lab.refuse(
                            sender,
                            "place 9",
                            new MoveIncubatorEggPacket(id, 9, number, RIGHT_PX, MID_PY));
                    lab.refuse(
                            sender,
                            "old egg",
                            new MoveIncubatorEggPacket(id, 0, number - 1, RIGHT_PX, MID_PY));
                    lab.refuse(
                            sender,
                            "outside x",
                            new MoveIncubatorEggPacket(id, 0, number, -1, MID_PY));
                    lab.refuse(
                            sender,
                            "outside y",
                            new MoveIncubatorEggPacket(id, 0, number, RIGHT_PX, -1));
                });
    }

    /** Checks the source menu while an assembled and linked destination stays in reach. */
    public void onlyAValidMenuCanSwitchMachines(GameTestHelper helper) {
        var machine = MachineFrameworkGameTests.assemble(helper, MASTER);
        var linked = MachineFrameworkGameTests.assemble(helper, LINKED);
        var lab = new Lab(helper, machine, linked);
        lab.check(
                id -> new SwitchMachineTabPayload(id, linked.getBlockPos()),
                sender -> {
                    MachineFrameworkGameTests.assertMenuOpen(helper, sender, linked);
                    helper.assertTrue(sender.containerMenu.getCarried().isEmpty(), "tab cursor");
                    helper.assertValueEqual(
                            sender.getInventory().countItem(Items.APPLE),
                            2,
                            "items returned by the switch");
                },
                sender -> {
                    int id = sender.containerMenu.containerId;
                    helper.assertTrue(MachineMenu.isInTabReach(lab.other, sender), "other too far");
                    lab.refuse(
                            sender,
                            "unlinked tab",
                            new SwitchMachineTabPayload(id, lab.other.getBlockPos()));
                    lab.refuse(
                            sender,
                            "same tab",
                            new SwitchMachineTabPayload(id, machine.getBlockPos()));
                    lab.refuse(
                            sender,
                            "no machine",
                            new SwitchMachineTabPayload(id, machine.getBlockPos().above(5)));
                });
    }

    private <T extends CustomPacketPayload> void send(ServerPlayer sender, T message) {
        // The register pairs each type with the handler of that same Entry<T>.
        @SuppressWarnings("unchecked")
        var handler = (BiConsumer<T, ServerPlayer>) handlers.get(message.type());
        Objects.requireNonNull(handler, () -> "No handler for " + message.type())
                .accept(message, sender);
    }

    private final class Lab {
        private final GameTestHelper helper;
        private final MachineBlockEntity source;
        private final MachineBlockEntity linked;
        private final MachineBlockEntity other;
        private final List<MachineBlockEntity> machines;
        private final CompoundTag initial;

        private Lab(GameTestHelper helper, MachineBlockEntity source, MachineBlockEntity linked) {
            this.helper = helper;
            this.source = source;
            this.linked = linked;
            this.other = ProcessorFixtures.place(helper, OTHER);
            this.machines = List.of(source, linked, other);
            this.initial = save(source);
        }

        private CompoundTag save(MachineBlockEntity machine) {
            return machine.saveWithFullMetadata(helper.getLevel().registryAccess()).copy();
        }

        private void checkGenome() {
            helper.assertFalse(
                    save(source)
                            .getCompoundOrEmpty("DinoData")
                            .equals(initial.getCompoundOrEmpty("DinoData")),
                    "genome did not change");
        }

        private void check(
                IntFunction<CustomPacketPayload> request,
                Consumer<ServerPlayer> success,
                Consumer<ServerPlayer> wrongNumbers) {
            var previous = MachineNetworks.lookup();
            var group = List.of(source.getBlockPos(), linked.getBlockPos());
            MachineNetworks.setLookup((level, pos) ->
                    level == helper.getLevel() && group.contains(pos)
                            ? group
                            : previous.machinesLinkedTo(level, pos));
            try {
                helper.assertValueEqual(source.linkedMachines(), group, "test links");
                accept(request, success);
                source.loadWithComponents(
                        TagValueInput.create(
                                ProblemReporter.DISCARDING,
                                helper.getLevel().registryAccess(),
                                initial.copy()));
                checkSenders(request, wrongNumbers);
                // Nothing in the reset or any refusal may have made the request ineffective.
                accept(request, success);
            } finally {
                MachineNetworks.setLookup(previous);
            }
            helper.succeed();
        }

        private void accept(
                IntFunction<CustomPacketPayload> request, Consumer<ServerPlayer> success) {
            var player = open(makeMenuPlayer(helper, MASTER), source);
            var message = request.apply(player.containerMenu.containerId);
            prepare(player, message);
            send(player, message);
            success.accept(player);
            player.closeContainer();
        }

        private void checkSenders(
                IntFunction<CustomPacketPayload> request, Consumer<ServerPlayer> wrongNumbers) {
            var player = open(makeMenuPlayer(helper, MASTER), source);
            int oldId = player.containerMenu.containerId;
            player.closeContainer();
            helper.assertTrue(player.containerMenu == player.inventoryMenu, "menu did not close");
            var message = request.apply(player.containerMenu.containerId);
            prepare(player, message);
            refuse(player, "closed menu", message);

            open(player, other);
            message = request.apply(player.containerMenu.containerId);
            prepare(player, message);
            refuse(player, "another machine menu", message);

            open(player, source);
            int id = player.containerMenu.containerId;
            message = request.apply(id);
            prepare(player, message);
            if (!(message instanceof BasePickPayload || message instanceof UpdateEditInfoPacket)) {
                helper.assertTrue(id != oldId, "old menu id did not change");
                refuse(player, "old menu id", request.apply(oldId));
            }
            wrongNumbers.accept(player);
            checkPlayerState(player, request);
        }

        private void checkPlayerState(
                ServerPlayer player, IntFunction<CustomPacketPayload> request) {
            var spectator = open(IncubatorFixtures.spectator(helper, MASTER), source);
            var watched = request.apply(spectator.containerMenu.containerId);
            prepare(spectator, watched);
            helper.assertTrue(spectator.isSpectator(), "sender is not a spectator");
            refuse(spectator, "spectator", watched);

            // Move beyond the source only. A reachable target must not rescue an invalid tab.
            var message = request.apply(player.containerMenu.containerId);
            standAt(helper, player, MASTER.east(9), 0);
            helper.assertFalse(player.containerMenu.stillValid(player), "source still in reach");
            helper.assertTrue(MachineMenu.isInTabReach(linked, player), "linked machine too far");
            refuse(player, "out of reach", message);

            standAt(helper, player, MASTER, 2);
            player.setHealth(0);
            helper.assertFalse(player.isAlive(), "sender is still alive");
            helper.assertTrue(player.containerMenu.stillValid(player), "dead sender out of reach");
            refuse(player, "dead sender", message);
        }

        private ServerPlayer open(ServerPlayer player, MachineBlockEntity machine) {
            MachineMenu.open(player, machine);
            helper.assertTrue(
                    player.containerMenu instanceof MachineMenu menu
                            && menu.machine() == machine
                            && menu.stillValid(player),
                    "wrong test menu");
            return player;
        }

        private void prepare(ServerPlayer player, CustomPacketPayload message) {
            player.getInventory().setItem(5, new ItemStack(Items.STONE, 11));
            player.getInventory().setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.DIAMOND));
            player.containerMenu.setCarried(
                    message instanceof PlaceIncubatorEggPacket
                            ? IncubatorFixtures.rexEgg()
                            : new ItemStack(Items.APPLE, 2));
        }

        private void refuse(ServerPlayer player, String reason, CustomPacketPayload message) {
            var before = snapshot(player);
            send(player, message);
            var after = snapshot(player);
            String what = message.type() + " " + reason;
            helper.assertValueEqual(after.saves, before.saves, what + " machine saves");
            helper.assertValueEqual(after.menu, before.menu, what + " open menu");
            helper.assertTrue(ItemStack.matches(after.cursor, before.cursor), what + " cursor");
            helper.assertTrue(
                    ItemStack.listMatches(after.items, before.items), what + " inventory");
            helper.assertValueEqual(after.colourTries, before.colourTries, what + " colour tries");
        }

        private Snapshot snapshot(ServerPlayer player) {
            var menu = player.containerMenu;
            BlockPos pos = menu instanceof MachineMenu open ? open.machine().getBlockPos() : null;
            return new Snapshot(
                    machines.stream().map(this::save).toList(),
                    new OpenMenu(menu.getClass(), menu.containerId, pos),
                    menu.getCarried().copy(),
                    MachineClickGameTests.contents(player.getInventory()),
                    colourTries(player));
        }
    }

    private record OpenMenu(Class<?> type, int id, @Nullable BlockPos pos) {}

    private record Snapshot(
            List<CompoundTag> saves,
            OpenMenu menu,
            ItemStack cursor,
            List<ItemStack> items,
            long colourTries) {}
}
