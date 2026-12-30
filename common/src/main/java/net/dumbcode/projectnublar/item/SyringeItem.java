package net.dumbcode.projectnublar.item;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.InteractionEvent;
import java.util.Objects;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.AnimalVariants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.ScientificNames;
import net.dumbcode.projectnublar.item.api.DNADataItem;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.TagInit;
import net.dumbcode.projectnublar.syringe.rule.DrawKind;
import net.dumbcode.projectnublar.syringe.rule.DrawYield;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fish.TropicalFish;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jetbrains.annotations.Nullable;

/**
 * Draws a sample from a living mob on the server. A filled syringe holds a DNA sample, a bird
 * embryo, or the genome of a dinosaur embryo; its components tell which.
 */
public class SyringeItem extends DNADataItem {
    /** Bee sting for every successful syringe draw (D563). */
    private static final SoundEvent DRAW_SOUND = SoundEvents.BEE_STING;
    private static volatile @Nullable DrawRules drawRules;

    /** Creates the syringe with its registered item properties. */
    public SyringeItem(Properties properties) {
        super(properties);
    }

    /**
     * Returns one dinosaur-embryo syringe with a copy of the genome and no other component.
     *
     * @param genome the genome of the embryo
     * @throws NullPointerException if {@code genome} is null
     */
    public static ItemStack dinoEmbryo(DinoData genome) {
        Objects.requireNonNull(genome, "genome");
        ItemStack stack = new ItemStack(ItemInit.SYRINGE.get());
        genome.saveTo(stack);
        return stack;
    }

    /**
     * Supplies the live draw rules and registers the interaction callback on the first install.
     *
     * @param rules the donor lookup and damage setting supplied by the loader
     * @throws NullPointerException if {@code rules} is null
     */
    public static synchronized void installDrawRules(DrawRules rules) {
        Objects.requireNonNull(rules, "rules");
        if (drawRules == null) {
            InteractionEvent.INTERACT_ENTITY.register(SyringeItem::beforeEntityInteraction);
        }
        drawRules = rules;
    }

    /** The donor table and configured damage that the syringe reads for each draw. */
    public interface DrawRules {
        /**
         * Looks up the sample species for a syringe draw.
         *
         * @param target the entity type clicked with the syringe
         * @return the sample species, or null if the target has no donor row
         */
        @Nullable EntityType<?> donorFor(EntityType<?> target);

        /** Returns the configured damage in hit points. */
        double damage();
    }

    private static EventResult beforeEntityInteraction(Player player, Entity target,
            InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (player.isSpectator() || !(held.getItem() instanceof SyringeItem syringe)
                || hasSampleData(held) || !(target instanceof LivingEntity living)) {
            return EventResult.pass();
        }
        if (living instanceof ArmorStand) {
            // Vanilla would equip the empty syringe on the stand.
            return EventResult.interruptTrue();
        }
        if (!isVanillaMob(living)) {
            return EventResult.pass();
        }
        InteractionResult result = syringe.interactLivingEntity(held, player, living, hand);
        return result == InteractionResult.PASS ? EventResult.pass() : EventResult.interruptTrue();
    }

    private static boolean isVanillaMob(LivingEntity target) {
        return target instanceof Mob && target.isAlive()
                && !EntityType.getKey(target.getType()).getNamespace().equals(Constants.MODID);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player,
            LivingEntity target, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean vanillaMob = isVanillaMob(target);
        if (!held.is(this) || hasSampleData(held)) {
            return vanillaMob ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        DrawRules rules = currentRules();
        EntityType<?> type = target.getType();
        boolean embryo = target instanceof Animal animal && animal.is(TagInit.EMBRYO_ENTITY)
                && animal.isInLove();
        EntityType<?> donor = rules.donorFor(type);
        DrawKind kind = DrawKind.of(vanillaMob, embryo, donor != null);
        if (kind == DrawKind.NONE) {
            return InteractionResult.PASS;
        }
        if (!(target.level() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        if (kind == DrawKind.EMBRYO) {
            ItemStack embryoStack = held.copyWithCount(1);
            embryoStack.set(DataComponentInit.EMBRYO.get(), true);
            embryoStack.set(DataComponentInit.EMBRYO_DONOR.get(), type);
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, embryoStack));
            level.playSound(null, target.getX(), target.getY(), target.getZ(),
                    DRAW_SOUND, target.getSoundSource());
            return InteractionResult.CONSUME;
        }
        if (!hurtForDraw(level, player, target, (float) rules.damage())) {
            return InteractionResult.CONSUME;
        }

        ItemStack filled = new ItemStack(this);
        DNAData sample = new DNAData();
        sample.setSource(DnaSource.SYRINGE);
        sample.setEntityType(donor);
        sample.setDnaPercentage(DrawYield.fraction(level.getRandom().nextDouble()));
        sample.setVariant(AnimalVariants.of(target));
        if (target instanceof TropicalFish fish) {
            sample.addTFish(fish);
        }
        sample.saveTo(filled);
        player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, filled));
        level.playSound(null, target.getX(), target.getY(), target.getZ(),
                DRAW_SOUND, target.getSoundSource());
        return InteractionResult.CONSUME;
    }

    private static boolean hurtForDraw(ServerLevel level, Player player, LivingEntity target,
            float damage) {
        if (damage == 0) {
            return true;
        }
        int previous = target.invulnerableTime;
        target.invulnerableTime = 0;
        if (target.hurtServer(level, target.damageSources().playerAttack(player), damage)) {
            return true;
        }
        // An immune target keeps its protection and the syringe stays empty.
        target.invulnerableTime = previous;
        return false;
    }

    @Override
    public Component getName(ItemStack pStack) {
        DinoData genome = pStack.get(DataComponentInit.DINO_DATA.get());
        if (genome != null) {
            return isDinoEmbryo(pStack)
                    ? Component.translatable("item.projectnublar.syringe.dino_embryo",
                            ScientificNames.of(genome))
                    : super.getName(pStack);
        }
        if (pStack.has(DataComponentInit.EMBRYO.get())) {
            EntityType<?> donor = pStack.get(DataComponentInit.EMBRYO_DONOR.get());
            return donor == null ? Component.translatable("item.projectnublar.syringe.embryo")
                    : Component.translatable("item.projectnublar.syringe.embryo_of",
                            donor.getDescription());
        }
        return pStack.has(DataComponentInit.DNA_DATA.get()) ? sampleName() : super.getName(pStack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltips, TooltipFlag flag) {
        DinoData genome = stack.get(DataComponentInit.DINO_DATA.get());
        if (genome != null) {
            // The genome lines of DNADataItem read the base with no check, so they never run here.
            if (isDinoEmbryo(stack)) {
                tooltips.accept(Component.translatable("dna_state.projectnublar.full"));
                EggTooltip.appendGenome(genome, tooltips, EggTooltip.EggKind.UNINCUBATED,
                        Double.NaN);
            }
            return;
        }
        DNAData sample = stack.get(DataComponentInit.DNA_DATA.get());
        if (sample == null) {
            super.appendHoverText(stack, context, display, tooltips, flag);
            return;
        }
        appendSampleTooltip(sample, tooltips);
    }

    private static DrawRules currentRules() {
        DrawRules rules = drawRules;
        if (rules == null) {
            throw new IllegalStateException(
                    "Syringe draw rules were not installed at loader startup");
        }
        return rules;
    }

    static Component sampleName() {
        return Component.translatable("item.projectnublar.syringe.dna");
    }

    static void appendSampleTooltip(DNAData sample, Consumer<Component> tooltips) {
        tooltips.accept(Component.translatable("tooltip.projectnublar.syringe.contains",
                DNAData.percentText(sample.getDnaPercentage()), sample.getDonorLabel()));
        if (sample.getEntityType() == EntityTypes.TROPICAL_FISH) {
            tooltips.accept(sample.getFormattedFishColours());
        }
    }
}
