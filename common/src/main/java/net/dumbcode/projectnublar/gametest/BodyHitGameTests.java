package net.dumbcode.projectnublar.gametest;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.DinosaurPart;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of weapons and potions at the body box of a dinosaur (F2.2): at the neck, the head and
 * the sides, outside the box by which it walks, each has all of its effects on the animal. The
 * animal also looks round from its body box. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case. The arena and the still
 * animals are those of {@link MovementBoxGameTests}.
 */
public final class BodyHitGameTests {
    /** The neck of an adult Brachiosaurus, in blocks over its feet. It walks by a box of 5.74. */
    private static final double NECK = 11;

    /** From the middle of a Brachiosaurus to a projectile that starts: one block from its neck. */
    private static final double BESIDE_NECK = 2.2;

    /** Ticks in which a projectile meets the body, also a slow one. */
    private static final int FLIGHT_TICKS = 6;

    /** A minecart goes so far in a tick, for so many ticks. */
    private static final double CART_STEP = 0.4;

    private static final int CART_TICKS = 15;

    /** Ticks after which a new cloud of a lingering potion met the bodies in it. */
    private static final int CLOUD_TICKS = 30;

    /** The head of an adult Velociraptor: it walks by a box of 1.53, and its body ends at 2.1. */
    private static final double RAPTOR_HEAD = 1.9;

    /** The breast of a Velociraptor: a stab there meets its box and its part. */
    private static final double RAPTOR_BREAST = 1.2;

    /** From the eyes of a player to the middle of the animal, inside the reach of a spear. */
    private static final double SPEAR_BLOCKS = 3.3;

    /** Ticks in which a lab hatchling has looked for an adult at least one time. */
    private static final int HATCHLING_LOOK_TICKS = 50;

    /** Three scans of the 20-tick entity sensor, and then one scan. */
    private static final int NO_HUNT_TICKS = 60;

    private static final int SCAN_TICKS = 21;

    /** The yaw of a player who looks to higher x. */
    private static final float EAST = -90F;

    private BodyHitGameTests() {
        throw new AssertionError("No BodyHitGameTests instances");
    }

    // Arrows.

    /**
     * Piercing I goes through one animal and hurts the next one. The bolt meets the box of each
     * animal and its part, and counts them as one: it ends at the third animal, as with cows.
     */
    public static void aPiercingBoltHurtsTwoAnimalsInALineAndNotTheThird(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur first = GrowthGameTests.spawn(helper, type, 1);
        Dinosaur second = GrowthGameTests.spawn(helper, type, 1);
        Dinosaur third = GrowthGameTests.spawn(helper, type, 1);
        second.setPos(first.position().add(3, 0, 0));
        third.setPos(first.position().add(6, 0, 0));
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.enchant(
                level.registryAccess()
                        .lookupOrThrow(Registries.ENCHANTMENT)
                        .getOrThrow(Enchantments.PIERCING),
                1);
        Arrow bolt = new Arrow(level, 0, 0, 0, new ItemStack(Items.ARROW), crossbow);
        helper.assertValueEqual((int) bolt.getPierceLevel(), 1, "the pierce level of the bolt");
        float full = first.getHealth();
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> shoot(helper, bolt, first.position().add(-1.6, 1.5, 0), 3F))
                .thenExecuteAfter(
                        2 * FLIGHT_TICKS,
                        () -> {
                            helper.assertTrue(first.getHealth() < full, "the first is not hurt");
                            helper.assertTrue(second.getHealth() < full, "the second is not hurt");
                            helper.assertTrue(third.getHealth() == full, "the third is hurt");
                        })
                .thenSucceed();
    }

    /** The arrow turns round once, and not a second time at the part in the same tick. */
    public static void anArrowThatDoesNoDamageFallsInFrontOfTheAnimal(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), 1);
        animal.setInvulnerable(true);
        Arrow arrow = new Arrow(helper.getLevel(), 0, 0, 0, new ItemStack(Items.ARROW), null);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> shoot(helper, arrow, animal.position().add(-1.6, 1.5, 0), 3F))
                .thenExecuteAfter(
                        2 * FLIGHT_TICKS,
                        () -> {
                            double x = arrow.getX() - animal.getX();
                            helper.assertTrue(arrow.isAlive(), "the arrow is gone");
                            helper.assertTrue(x < -0.6, "the arrow is at " + x + " of the middle");
                        })
                .thenSucceed();
    }

    /**
     * Vanilla lets a projectile pass who sits in the vehicle of its shooter. A part sits there too.
     */
    public static void anArrowPassesAVelociraptorInTheBoatOfItsShooter(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        BlockPos middle = BlockPos.containing(helper.relativeVec(raptor.position()));
        Entity boat = helper.spawn(EntityTypes.OAK_BOAT, middle);
        Mob shooter = helper.spawnWithNoFreeWill(EntityTypes.COW, middle);
        shooter.startRiding(boat, true, true);
        raptor.startRiding(boat, true, true);
        float[] full = new float[1];
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            helper.assertTrue(raptor.getVehicle() == boat, "no raptor in the boat");
                            full[0] = raptor.getHealth();
                            shootThrough(level, shooter, shooter, raptor);
                        })
                .thenExecuteAfter(
                        FLIGHT_TICKS,
                        () -> {
                            helper.assertTrue(raptor.getHealth() == full[0], "the arrow hit it");
                            shootThrough(level, null, shooter, raptor);
                            shooter.discard();
                        })
                .thenExecuteAfter(
                        FLIGHT_TICKS,
                        () ->
                                helper.assertTrue(
                                        raptor.getHealth() < full[0],
                                        "no arrow from outside hits it"))
                .thenSucceed();
    }

    /** Shoots from one block behind the first passenger over it at the second one. */
    private static void shootThrough(
            ServerLevel level, @Nullable LivingEntity owner, Entity first, Entity second) {
        Vec3 way = second.position().subtract(first.position()).normalize();
        Arrow arrow = new Arrow(level, 0, 0, 0, new ItemStack(Items.ARROW), null);
        arrow.setOwner(owner);
        arrow.setPos(first.position().subtract(way).add(0, 1, 0));
        arrow.shoot(way.x, 0, way.z, 3F, 0F);
        level.addFreshEntity(arrow);
    }

    /** A vehicle moves its passenger after the passenger's tick. */
    public static void thePartsOfAnAnimalStayWithItInAMovingMinecart(GameTestHelper helper) {
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Entity cart =
                helper.spawn(
                        EntityTypes.MINECART,
                        BlockPos.containing(helper.relativeVec(raptor.position())).west(3));
        cart.setNoGravity(true);
        raptor.startRiding(cart, true, true);
        helper.startSequence()
                .thenIdle(GrowthGameTests.SETTLE_TICKS)
                .thenExecuteFor(
                        CART_TICKS,
                        () -> {
                            helper.assertTrue(raptor.getVehicle() == cart, "it left the cart");
                            List<DinosaurPart> parts =
                                    helper.getLevel()
                                            .getEntitiesOfClass(
                                                    DinosaurPart.class,
                                                    raptor.bodyBoxInWorld().inflate(2),
                                                    part -> part.getParent() == raptor);
                            helper.assertFalse(parts.isEmpty(), "it has no part");
                            for (DinosaurPart part : parts) {
                                helper.assertTrue(
                                        Math.abs(part.getX() - raptor.getX()) < 1.0E-3,
                                        "a part is " + (part.getX() - raptor.getX()) + " away");
                            }
                            cart.setPos(cart.position().add(CART_STEP, 0, 0));
                        })
                .thenSucceed();
    }

    // Projectiles with an effect.

    /** Vanilla gives Wither and Levitation to a living entity only, and a part is none. */
    public static void aWitherSkullAndAShulkerBulletAtANeckGiveTheirEffects(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.BRACHIOSAURUS.get(), 1);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            WitherSkull skull = new WitherSkull(EntityTypes.WITHER_SKULL, level);
                            shootAtNeck(helper, animal, skull);
                        })
                .thenExecuteAfter(
                        FLIGHT_TICKS,
                        () -> {
                            assertHasEffect(helper, animal, MobEffects.WITHER, "a wither skull");
                            animal.invulnerableTime = 0;
                            ShulkerBullet bullet =
                                    new ShulkerBullet(EntityTypes.SHULKER_BULLET, level);
                            shootAtNeck(helper, animal, bullet);
                        })
                .thenExecuteAfter(
                        FLIGHT_TICKS,
                        () ->
                                assertHasEffect(
                                        helper, animal, MobEffects.LEVITATION, "a shulker bullet"))
                .thenSucceed();
    }

    /** Swiftness of 3 minutes: a potion that breaks at a body works for its full time. */
    public static void aSplashPotionThatBreaksAtANeckWorksInFull(GameTestHelper helper) {
        ItemStack potion = PotionContents.createItemStack(Items.SPLASH_POTION, Potions.SWIFTNESS);
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.BRACHIOSAURUS.get(), 1);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () ->
                                shootAtNeck(
                                        helper,
                                        animal,
                                        new ThrownSplashPotion(helper.getLevel(), 0, 0, 0, potion)))
                .thenExecuteAfter(
                        FLIGHT_TICKS,
                        () -> {
                            assertHasEffect(helper, animal, MobEffects.SPEED, "a splash potion");
                            MobEffectInstance effect = animal.getEffect(MobEffects.SPEED);
                            int ticks = effect == null ? 0 : effect.getDuration();
                            helper.assertTrue(
                                    ticks >= 3_600 - FLIGHT_TICKS, "it works for " + ticks);
                            assertHasMovementBox(helper, animal);
                        })
                .thenSucceed();
    }

    /** The cloud stays where the potion broke, 5 blocks over the box by which the animal walks. */
    public static void aLingeringPotionThatBreaksAtANeckReachesTheAnimal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack potion =
                PotionContents.createItemStack(Items.LINGERING_POTION, Potions.SWIFTNESS);
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.BRACHIOSAURUS.get(), 1);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () ->
                                shootAtNeck(
                                        helper,
                                        animal,
                                        new ThrownLingeringPotion(level, 0, 0, 0, potion)))
                .thenExecuteAfter(
                        CLOUD_TICKS,
                        () -> {
                            List<AreaEffectCloud> clouds =
                                    level.getEntitiesOfClass(
                                            AreaEffectCloud.class, animal.bodyBoxInWorld());
                            // They are above the arena, which vanilla does not clear.
                            clouds.forEach(AreaEffectCloud::discard);
                            helper.assertValueEqual(clouds.size(), 1, "the clouds at its neck");
                            assertHasEffect(helper, animal, MobEffects.SPEED, "a cloud");
                            assertHasMovementBox(helper, animal);
                        })
                .thenSucceed();
    }

    /**
     * Vanilla looks for bodies from 4 blocks below a potion, in sections of 16 blocks. The feet of
     * this animal are near the top of a section, and its neck is in the next one.
     */
    public static void aSplashPotionReachesANeckWhoseFeetAreInALowerSection(GameTestHelper helper) {
        reachesNeckOverSection(helper, Items.SPLASH_POTION, FLIGHT_TICKS);
    }

    /** The same with the cloud of a lingering potion. */
    public static void aLingeringPotionReachesANeckWhoseFeetAreInALowerSection(
            GameTestHelper helper) {
        reachesNeckOverSection(helper, Items.LINGERING_POTION, CLOUD_TICKS);
    }

    private static void reachesNeckOverSection(
            GameTestHelper helper, Item potionItem, int effectTicks) {
        ServerLevel level = helper.getLevel();
        ItemStack potion = PotionContents.createItemStack(potionItem, Potions.SWIFTNESS);
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.BRACHIOSAURUS.get(), 1);
        // It has no AI, so it stays in the air.
        int up = Math.floorMod(14 - animal.getBlockY(), 16);
        Vec3 feet = animal.position().add(0, up, 0);
        animal.setPos(feet);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            Projectile thrown =
                                    potionItem == Items.SPLASH_POTION
                                            ? new ThrownSplashPotion(level, 0, 0, 0, potion)
                                            : new ThrownLingeringPotion(level, 0, 0, 0, potion);
                            shootAtNeck(helper, animal, thrown);
                        })
                .thenExecuteAfter(
                        effectTicks,
                        () -> {
                            // They are above the arena, which vanilla does not clear.
                            level.getEntitiesOfClass(AreaEffectCloud.class, animal.bodyBoxInWorld())
                                    .forEach(AreaEffectCloud::discard);
                            assertHasEffect(helper, animal, MobEffects.SPEED, "a potion");
                            assertHasMovementBox(helper, animal);
                            helper.assertValueEqual(animal.position(), feet, "its place");
                        })
                .thenSucceed();
    }

    /**
     * The hook holds the animal and not its part, and the rod pulls the animal to the player. On
     * NeoForge the hook takes the part first, and the next tick of the animal gives it the animal.
     */
    public static void aFishingHookAtANeckHoldsTheAnimal(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.BRACHIOSAURUS.get(), 1);
        ServerPlayer player =
                MachineFrameworkGameTests.makeMenuPlayer(helper, GrowthGameTests.MIDDLE);
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        player.setItemInHand(InteractionHand.MAIN_HAND, rod);
        FishingHook[] hook = new FishingHook[1];
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            lookEast(player, animal.position().add(-4, NECK, 0));
                            hook[0] = new FishingHook(player, helper.getLevel(), 0, 0);
                            helper.getLevel().addFreshEntity(hook[0]);
                        })
                .thenExecuteAfter(
                        FLIGHT_TICKS,
                        () -> {
                            tickNear(helper, animal, player);
                            Entity held = hook[0].getHookedIn();
                            hook[0].retrieve(rod);
                            helper.assertTrue(held == animal, "the hook holds " + held);
                            double pull = animal.getDeltaMovement().x;
                            helper.assertTrue(pull < 0, "the rod pulls it by " + pull);
                        })
                .thenSucceed();
    }

    // A spectator.

    /** In a part he would look from a box that never turns. */
    public static void aSpectatorWhoClicksAPartLooksThroughTheAnimal(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), 1);
        Dinosaur other = GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), 1);
        other.setPos(animal.position().add(4, 0, 0));
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            List<DinosaurPart> parts =
                                    helper.getLevel()
                                            .getEntitiesOfClass(
                                                    DinosaurPart.class, animal.bodyBoxInWorld());
                            helper.assertValueEqual(parts.size(), 1, "the parts of the animal");
                            Watcher watcher = new Watcher(helper.getLevel(), parts.getFirst());
                            tickNear(helper, other, watcher);
                            helper.assertTrue(
                                    watcher.getCamera() == parts.getFirst(),
                                    "another animal takes the camera");
                            tickNear(helper, animal, watcher);
                            helper.assertTrue(
                                    watcher.getCamera() == animal,
                                    "he looks through " + watcher.getCamera());
                        })
                .thenSucceed();
    }

    /**
     * A spectator who only keeps his camera. Vanilla's own moves the player with it, which needs a
     * player that is in the world.
     */
    private static final class Watcher extends ServerPlayer {
        private @Nullable Entity watched;

        Watcher(ServerLevel level, Entity watched) {
            super(
                    level.getServer(),
                    level,
                    new GameProfile(UUID.randomUUID(), "test-mock-player"),
                    ClientInformation.createDefault());
            this.watched = watched;
        }

        @Override
        public Entity getCamera() {
            return this.watched == null ? this : this.watched;
        }

        @Override
        public void setCamera(@Nullable Entity newCamera) {
            this.watched = newCamera;
        }
    }

    // Spears and spins.

    /**
     * The charge gives the animal its damage and its push, and wears the spear by one hit. It meets
     * the part in two ticks here, and counts once in its 10 ticks.
     */
    public static void aSpearChargeAtAPartPushesTheAnimalAndWearsTheSpearOnce(
            GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        ItemStack spear = new ItemStack(Items.IRON_SPEAR);
        // The player of a test stands, so this spear needs no speed.
        spear.set(
                DataComponents.KINETIC_WEAPON,
                new KineticWeapon(
                        10,
                        0,
                        Optional.empty(),
                        KineticWeapon.Condition.ofAttackerSpeed(100, 0F),
                        KineticWeapon.Condition.ofRelativeSpeed(100, 0F),
                        0F,
                        1F,
                        Optional.empty(),
                        Optional.empty()));
        float full = animal.getHealth();
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            Player player = spearman(helper, animal, RAPTOR_HEAD, spear);
                            player.startUsingItem(InteractionHand.MAIN_HAND);
                            for (int tick = 0; tick < 2; tick++) {
                                spear.onUseTick(
                                        helper.getLevel(),
                                        player,
                                        player.getUseItemRemainingTicks());
                            }
                            helper.assertTrue(animal.getHealth() < full, "it is not hurt");
                            double push = animal.getDeltaMovement().x;
                            helper.assertTrue(push > 0.01, "it is pushed by " + push);
                            helper.assertValueEqual(spear.getDamageValue(), 1, "the wear");
                        })
                .thenSucceed();
    }

    /**
     * The player stands, and the Velociraptor runs at him with 7.5 blocks per second. An iron spear
     * needs 4.6, so that is a hit of 1 + 7. It points at the head and meets the part alone.
     */
    public static void aSpearHeldAgainstARunningVelociraptorHurtsItAtItsHead(
            GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        ItemStack spear = new ItemStack(Items.IRON_SPEAR);
        KineticWeapon iron = spear.get(DataComponents.KINETIC_WEAPON);
        helper.assertTrue(iron != null, "a spear has no charge");
        // A real one works after 12 ticks. This one works at once, with the speeds of a real one.
        spear.set(
                DataComponents.KINETIC_WEAPON,
                new KineticWeapon(
                        iron.contactCooldownTicks(),
                        0,
                        iron.dismountConditions(),
                        iron.knockbackConditions(),
                        iron.damageConditions(),
                        iron.forwardMovement(),
                        iron.damageMultiplier(),
                        iron.sound(),
                        iron.hitSound()));
        float full = animal.getHealth();
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            animal.setPos(animal.position().add(-7.5 / 20, 0, 0));
                            // Its own tick measures its speed.
                            animal.tick();
                            Player player = spearman(helper, animal, RAPTOR_HEAD, spear);
                            player.startUsingItem(InteractionHand.MAIN_HAND);
                            spear.onUseTick(
                                    helper.getLevel(), player, player.getUseItemRemainingTicks());
                            float damage = full - animal.getHealth();
                            helper.assertTrue(damage > 3, "the spear does " + damage);
                        })
                .thenSucceed();
    }

    /** A jab at the head meets the part alone. One at the breast meets the box and the part. */
    public static void aSpearJabCountsOnceForTheAnimalAndItsPart(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        ItemStack spear = new ItemStack(Items.IRON_SPEAR);
        PiercingWeapon jab = spear.get(DataComponents.PIERCING_WEAPON);
        helper.assertTrue(jab != null, "a spear does not jab");
        GameTestSequence sequence = helper.startSequence().thenIdle(GrowthGameTests.SETTLE_TICKS);
        int wear = 0;
        for (double height : new double[] {RAPTOR_HEAD, RAPTOR_BREAST}) {
            wear++;
            int expected = wear;
            sequence.thenExecuteAfter(
                    1,
                    () -> {
                        animal.invulnerableTime = 0;
                        float before = animal.getHealth();
                        Player player = spearman(helper, animal, height, spear);
                        jab.attack(player, EquipmentSlot.MAINHAND);
                        String what = "a jab at " + height;
                        helper.assertTrue(animal.getHealth() < before, what + " does not hurt it");
                        helper.assertValueEqual(
                                spear.getDamageValue(), expected, "the wear after " + what);
                    });
        }
        sequence.thenSucceed();
    }

    /**
     * A player spins with Riptide past the feet and into the neck. The spin hits once, and throws
     * the player back.
     */
    public static void aSpinWithRiptideIntoANeckHitsOnceAndBouncesOff(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.BRACHIOSAURUS.get(), 1);
        float full = animal.getHealth();
        ServerPlayer player =
                MachineFrameworkGameTests.makeMenuPlayer(helper, GrowthGameTests.MIDDLE);
        player.startAutoSpinAttack(20, 8F, new ItemStack(Items.TRIDENT));
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            // The player is 0.6 wide, and the neck begins 1.185 from the middle.
                            spinAt(helper, animal, player, -1.6);
                            helper.assertTrue(
                                    animal.getHealth() == full, "a spin beside the neck hurts it");

                            spinAt(helper, animal, player, -1.4);
                            float hurt = animal.getHealth();
                            helper.assertTrue(hurt < full, "the spin does not hurt it");
                            helper.assertTrue(
                                    player.getDeltaMovement().x < 0 && player.hurtMarked,
                                    "the player goes on by " + player.getDeltaMovement());

                            animal.invulnerableTime = 0;
                            spinAt(helper, animal, player, -1.4);
                            helper.assertTrue(
                                    animal.getHealth() >= hurt, "the same spin hurts it again");
                        })
                .thenSucceed();
    }

    /** Lets the animal tick once with a spinning player at its neck, who came from the west. */
    private static void spinAt(
            GameTestHelper helper, Dinosaur animal, ServerPlayer player, double x) {
        player.snapTo(animal.position().add(x, NECK - 1, 0));
        player.setKnownMovement(new Vec3(0.5, 0, 0));
        tickNear(helper, animal, player);
    }

    /** Lets the animal tick once with a player in its level, who is in no player list else. */
    private static void tickNear(GameTestHelper helper, Dinosaur animal, ServerPlayer player) {
        List<ServerPlayer> players = helper.getLevel().players();
        players.add(player);
        try {
            animal.tick();
        } finally {
            players.remove(player);
        }
    }

    // The bite of a mob.

    /**
     * A zombie reaches 1.128 blocks from its middle. At 1.6 blocks that is the body of a
     * Gallimimus, which ends at 0.6, and not the box by which it walks, which ends at 0.4.
     */
    public static void aZombieReachesTheBodyAndNotOnlyTheMovementBox(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), 1);
        Mob zombie = EntityTypes.ZOMBIE.create(helper.getLevel(), EntitySpawnReason.EVENT);
        helper.assertTrue(zombie != null, "no zombie");
        zombie.snapTo(animal.position().add(1.6, 0, 0));
        helper.assertTrue(
                zombie.isWithinMeleeAttackRange(animal), "it does not reach the side of the body");
        zombie.snapTo(animal.position().add(1.8, 0, 0));
        helper.assertFalse(
                zombie.isWithinMeleeAttackRange(animal), "it reaches farther than the body");
        helper.succeed();
    }

    // The searches of the animal.

    /**
     * The adult is 16.7 blocks over the feet of a hatchling that is 0.994 blocks high and walks by
     * a box of 0.459. It looks 16 blocks up from its body.
     */
    public static void aLabHatchlingSeesAnAdultFromItsBodyBox(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.BRACHIOSAURUS.get();
        Dinosaur hatchling = GrowthGameTests.spawn(helper, type, 0);
        GrowthGameTests.assertNear(
                helper,
                hatchling.bodyBox().height(),
                0.994,
                GrowthGameTests.TOLERANCE,
                "the height of the hatchling");
        LabHatchling.onHatch(hatchling);
        helper.assertTrue(hatchling.isAlone(), "it is not alone after the hatch");
        Dinosaur adult = GrowthGameTests.spawn(helper, type, 1);
        adult.setPos(hatchling.position().add(0, 16.7, 0));
        helper.startSequence()
                .thenExecuteAfter(
                        HATCHLING_LOOK_TICKS,
                        () -> {
                            boolean isAlone = hatchling.isAlone();
                            adult.discard();
                            helper.assertFalse(isAlone, "it does not see the adult");
                        })
                .thenSucceed();
    }

    /**
     * The meat hangs 21.8 blocks over the feet of a hungry Velociraptor. That is inside 20 blocks
     * of its body, which is 2.1 high, and not of the box of 1.53 by which it walks. So it starts no
     * hunt until the meat is gone.
     */
    public static void aHungryVelociraptorWithMeatInReachOfItsBodyStartsNoHunt(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Dinosaur hunter = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        hunter.setNoAi(false);
        LivingEntity cow =
                helper.spawnWithNoFreeWill(EntityTypes.COW, GrowthGameTests.MIDDLE.offset(4, 0, 0));
        Vec3 place = hunter.position().add(0, 2.1 + Dinosaur.FOOD_ITEM_RANGE - 0.3, 0);
        ItemEntity meat =
                new ItemEntity(
                        helper.getLevel(),
                        place.x,
                        place.y,
                        place.z,
                        new ItemStack(Items.BEEF),
                        0,
                        0,
                        0);
        meat.setNoGravity(true);
        helper.getLevel().addFreshEntity(meat);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            hunter.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                            DinoNeedsUtils.setCurrentHunger(
                                    hunter, DinoNeedsUtils.getMaxHunger(hunter) / 2);
                        })
                .thenExecuteFor(
                        NO_HUNT_TICKS,
                        () -> assertHunts(helper, hunter, null, "with meat in its range"))
                .thenExecute(meat::discard)
                .thenExecuteAfter(
                        SCAN_TICKS,
                        () -> assertHunts(helper, hunter, cow, "with no meat in its range"))
                .thenSucceed();
    }

    private static void assertHunts(
            GameTestHelper helper, Dinosaur hunter, @Nullable LivingEntity prey, String when) {
        LivingEntity target = BrainUtil.getMemory(hunter, MemoryModuleType.ATTACK_TARGET);
        helper.assertTrue(target == prey, "its target " + when + " is " + target);
    }

    // Set-up and checks.

    private static void shootAtNeck(GameTestHelper helper, Dinosaur animal, Projectile projectile) {
        shoot(helper, projectile, animal.position().add(-BESIDE_NECK, NECK, 0), 0.6F);
    }

    /** Shoots a projectile to higher x. */
    private static void shoot(
            GameTestHelper helper, Projectile projectile, Vec3 from, float speed) {
        projectile.setPos(from);
        projectile.shoot(1, 0, 0, speed, 0F);
        helper.getLevel().addFreshEntity(projectile);
    }

    /** A player whose spear points at a height of the animal, level and from the west. */
    private static Player spearman(
            GameTestHelper helper, Dinosaur animal, double height, ItemStack spear) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, spear);
        lookEast(player, animal.position().add(-SPEAR_BLOCKS, height, 0));
        return player;
    }

    /** Puts the eyes of a player at a place, with a level look to higher x. */
    private static void lookEast(Player player, Vec3 eyes) {
        player.snapTo(eyes.x, eyes.y - player.getEyeHeight(), eyes.z, EAST, 0F);
        player.setYHeadRot(EAST);
    }

    private static void assertHasEffect(
            GameTestHelper helper, Dinosaur animal, Holder<MobEffect> effect, String what) {
        helper.assertTrue(animal.hasEffect(effect), what + " at its neck does not give its effect");
    }

    /** After the hit it walks by its own box again. */
    private static void assertHasMovementBox(GameTestHelper helper, Dinosaur animal) {
        GrowthGameTests.assertNear(
                helper,
                animal.getBoundingBox().getYsize(),
                5.74,
                GrowthGameTests.TOLERANCE,
                "the height of the box by which it walks");
    }
}
