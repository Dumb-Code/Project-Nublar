package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gametest.DebugToolGameTests.KeepingListener;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * GameTests of the message about a dinosaur's death (D1201): vanilla's own, to the owner alone.
 * Only on Fabric are the players logged in, so only there would a line to all players reach them
 * ({@link DebugToolGameTests#placeOnline}).
 */
public final class DeathMessageGameTests {
    private DeathMessageGameTests() {
        throw new AssertionError("No DeathMessageGameTests instances");
    }

    /** The owner gets one message, and another player gets none. */
    public static void onlyTheOwnerGetsTheDeathMessage(GameTestHelper helper) {
        check(
                helper,
                scene -> {
                    scene.animal.setOwner(scene.owner);
                    Component name = scene.animal.getDisplayName();
                    scene.kill();
                    scene.assertOwnerGot(
                            List.of(Component.translatable("death.attack.genericKill", name)));
                });
    }

    /** The game rule {@code show_death_messages} is off. */
    public static void withTheGameRuleOffNobodyGetsOne(GameTestHelper helper) {
        check(
                helper,
                scene -> {
                    scene.animal.setOwner(scene.owner);
                    boolean wasOn = scene.level.getGameRules().get(GameRules.SHOW_DEATH_MESSAGES);
                    setDeathMessages(scene.level, false);
                    try {
                        scene.kill();
                    } finally {
                        setDeathMessages(scene.level, wasOn);
                    }
                    scene.assertOwnerGot(List.of());
                });
    }

    private static void setDeathMessages(ServerLevel level, boolean isOn) {
        level.getGameRules().set(GameRules.SHOW_DEATH_MESSAGES, isOn, level.getServer());
    }

    /** An animal from the lab belongs to nobody. */
    public static void anAnimalWithNoOwnerSendsNoMessage(GameTestHelper helper) {
        check(
                helper,
                scene -> {
                    scene.kill();
                    scene.assertOwnerGot(List.of());
                });
    }

    /**
     * An animal dies at its last day without food, and its last day without water comes in the same
     * tick. No damage is recorded, so the message names no cause.
     */
    public static void aDeathOfHungerSendsOneMessageToTheOwner(GameTestHelper helper) {
        check(
                helper,
                scene -> {
                    Dinosaur animal = scene.animal;
                    animal.setOwner(scene.owner);
                    Component name = animal.getDisplayName();
                    SpeciesData.CarriedOver needs = animal.getSpeciesData().carriedOver();
                    int foodDays = needs.maxDaysWithoutFood();
                    int waterDays = needs.maxDaysWithoutWater();
                    DinoNeedsUtils.tickHunger(animal, foodDays, foodDays);
                    DinoNeedsUtils.tickThirst(animal, waterDays, waterDays);
                    helper.assertTrue(animal.isDeadOrDying(), "the hunger did not kill it");
                    scene.assertOwnerGot(
                            List.of(Component.translatable("death.attack.generic", name)));
                });
    }

    /** Runs a test with a new animal and two players, and checks that the bystander got nothing. */
    private static void check(GameTestHelper helper, SceneCheck test) {
        ServerPlayer owner = player(helper);
        ServerPlayer bystander = player(helper);
        PlayerList online = helper.getLevel().getServer().getPlayerList();
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        try {
            DebugToolGameTests.placeOnline(online, owner);
            DebugToolGameTests.placeOnline(online, bystander);
            // Fresh listeners: the first ones got the packets of the two log-ins.
            new KeepingListener(owner);
            new KeepingListener(bystander);

            test.run(new Scene(helper, helper.getLevel(), animal, owner));
            helper.assertValueEqual(
                    DebugToolGameTests.messages(bystander, false),
                    List.of(),
                    "the messages to the bystander");
        } finally {
            DebugToolGameTests.leave(online, owner);
            DebugToolGameTests.leave(online, bystander);
            animal.discard();
        }
        helper.succeed();
    }

    private static ServerPlayer player(GameTestHelper helper) {
        return DebugToolGameTests.player(helper, GameType.SURVIVAL, PermissionSet.NO_PERMISSIONS);
    }

    /** One test, from the choice of the owner to the check of what the owner got. */
    @FunctionalInterface
    private interface SceneCheck {
        void run(Scene scene);
    }

    /** An animal that belongs to nobody yet, and the player who can be its owner. */
    private record Scene(
            GameTestHelper helper, ServerLevel level, Dinosaur animal, ServerPlayer owner) {

        /** Kills the animal as the command {@code /kill} does. */
        void kill() {
            this.animal.kill(this.level);
            this.helper.assertTrue(this.animal.isDeadOrDying(), "the kill left it alive");
        }

        void assertOwnerGot(List<Component> expected) {
            this.helper.assertValueEqual(
                    DebugToolGameTests.messages(this.owner, false),
                    expected,
                    "the messages to the owner");
        }
    }
}
