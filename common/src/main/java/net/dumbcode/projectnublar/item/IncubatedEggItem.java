package net.dumbcode.projectnublar.item;

import net.dumbcode.projectnublar.api.dinosaur.CloneRoll;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.HatchLedger;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.item.api.DNADataItem;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

public class IncubatedEggItem extends DNADataItem {
    /** The hunger bar of a hatchling: full. */
    private static final float HATCH_HUNGER = 100.0F;
    /** The thirst bar of a hatchling: full, the synced default it had before. */
    private static final float HATCH_THIRST = 100.0F;

    public IncubatedEggItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext pContext) {
        if (pContext.getLevel().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if(pContext.getHand() == InteractionHand.OFF_HAND){
            return InteractionResult.FAIL;
        }
        DinoData dinoData = DinoData.fromStack(pContext.getItemInHand());
        if (dinoData != null) {
            EntityType<?> entityType = dinoData.getBaseDino();
            Dinosaur dinosaur = (Dinosaur) entityType.spawn((ServerLevel) pContext.getLevel(), pContext.getClickedPos().above(), EntitySpawnReason.EVENT);
            // The hatch roll (F1.5, decision 16): the animal gets its own variation of the egg's
            // genome; the egg keeps none. F1.9 keeps this call when it rebuilds the hatch.
            dinosaur.setDinoData(CloneRoll.roll(dinoData, dinosaur.getSpeciesData(),
                    pContext.getLevel().getRandom()));
            // The hatch ledger (F1.5 Task 9, decision 16): the drive that the genome names counts
            // this clone the next time it is in a Sequencer. F1.9 keeps this call too.
            HatchLedger.recordHatch((ServerLevel) pContext.getLevel(), dinosaur.getDinoData());
            // Its first server tick keeps these bars: a full hunger and thirst bar, and full
            // stamina. setDinoData rebuilt the stats, so the stamina maximum is the one that the
            // genome's energy gene and roll give; that tick cuts a bar above it only when it
            // rebuilds the stats again.
            dinosaur.setStartingNeeds(HATCH_HUNGER, HATCH_THIRST,
                    DinoNeedsUtils.getMaxStamina(dinosaur));

            pContext.getItemInHand().shrink(1);
            return InteractionResult.CONSUME;
        }
        return super.useOn(pContext);
    }

    @Override
    public Component getName(ItemStack pStack) {
        return Component.translatable(this.getDescriptionId(), DinoData.fromStack(pStack).getFormattedType());
    }
}
