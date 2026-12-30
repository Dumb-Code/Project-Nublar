package net.dumbcode.projectnublar.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.DeferredSupplier;
import dev.architectury.registry.registries.RegistrySupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.EggPrinterSounds;
import net.dumbcode.projectnublar.block.entity.GeneratorSounds;
import net.dumbcode.projectnublar.block.entity.IncubatorSounds;
import net.dumbcode.projectnublar.sequencer.SequencerSounds;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;


/** Registers the mod's sound events. The id strings are frozen contracts. */
public class SoundInit {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Constants.MODID, Registries.SOUND_EVENT);

    public static final DeferredSupplier<SoundEvent> TYRANNOSAUR_ROAR = registerSoundEvents("entity.tyrannosaurus_rex.vocals.roar");
    public static final DeferredSupplier<SoundEvent> TYRANNOSAUR_GROWL = registerSoundEvents("entity.tyrannosaurus_rex.vocals.growl");
    public static final DeferredSupplier<SoundEvent> TYRANNOSAUR_BREATH = registerSoundEvents("entity.tyrannosaurus_rex.ambient");
    public static final DeferredSupplier<SoundEvent> TYRANNOSAUR_SNARL = registerSoundEvents("entity.tyrannosaurus_rex.attack.snarl");
    public static final DeferredSupplier<SoundEvent> TYRANNOSAUR_BITE = registerSoundEvents("entity.tyrannosaurus_rex.attack.bite");
    public static final DeferredSupplier<SoundEvent> TYRANNOSAUR_HURT = registerSoundEvents("entity.tyrannosaurus_rex.hurt");
    public static final DeferredSupplier<SoundEvent> TYRANNOSAUR_DEATH = registerSoundEvents("entity.tyrannosaurus_rex.death");
    /** The noises of a Parasaurolophus. The leader of a herd broadcasts when a journey starts. */
    public static final DeferredSupplier<SoundEvent> PARASAUROLOPHUS_AMBIENT =
            registerSoundEvents("entity.parasaurolophus.ambient");
    public static final DeferredSupplier<SoundEvent> PARASAUROLOPHUS_CALL =
            registerSoundEvents("entity.parasaurolophus.vocals.call");
    public static final DeferredSupplier<SoundEvent> PARASAUROLOPHUS_BROADCAST =
            registerSoundEvents("entity.parasaurolophus.vocals.broadcast");
    public static final DeferredSupplier<SoundEvent> PARASAUROLOPHUS_ROAR =
            registerSoundEvents("entity.parasaurolophus.vocals.roar");
    public static final DeferredSupplier<SoundEvent> PARASAUROLOPHUS_GROWL =
            registerSoundEvents("entity.parasaurolophus.vocals.growl");
    public static final DeferredSupplier<SoundEvent> PARASAUROLOPHUS_SNARL =
            registerSoundEvents("entity.parasaurolophus.attack.snarl");
    public static final DeferredSupplier<SoundEvent> PARASAUROLOPHUS_BITE =
            registerSoundEvents("entity.parasaurolophus.attack.bite");
    public static final DeferredSupplier<SoundEvent> PARASAUROLOPHUS_HURT =
            registerSoundEvents("entity.parasaurolophus.hurt");
    public static final DeferredSupplier<SoundEvent> PARASAUROLOPHUS_DEATH =
            registerSoundEvents("entity.parasaurolophus.death");
    /** The Basic Generator lights its fuel; the server plays it ({@link GeneratorSounds}). */
    public static final DeferredSupplier<SoundEvent> BASIC_GENERATOR_IGNITE =
            registerSoundEvents(GeneratorSounds.IGNITE_ID.getPath());
    /** The Basic Generator's loop while it burns; the client plays it. */
    public static final DeferredSupplier<SoundEvent> BASIC_GENERATOR_RUN =
            registerSoundEvents(GeneratorSounds.RUN_ID.getPath());
    /** The Basic Generator stops burning; the server plays it ({@link GeneratorSounds}). */
    public static final DeferredSupplier<SoundEvent> BASIC_GENERATOR_FUEL_OUT =
            registerSoundEvents(GeneratorSounds.FUEL_OUT_ID.getPath());
    /** The Advanced Generator starts burning. */
    public static final DeferredSupplier<SoundEvent> ADVANCED_GENERATOR_IGNITE =
            registerSoundEvents(GeneratorSounds.ADVANCED.ignite().getPath());
    /** The Advanced Generator's loop while it burns. */
    public static final DeferredSupplier<SoundEvent> ADVANCED_GENERATOR_RUN =
            registerSoundEvents(GeneratorSounds.ADVANCED.run().getPath());
    /** The Advanced Generator stops burning. */
    public static final DeferredSupplier<SoundEvent> ADVANCED_GENERATOR_FUEL_OUT =
            registerSoundEvents(GeneratorSounds.ADVANCED.fuelOut().getPath());
    /** The Advanced Generator warns that its network is overloaded. */
    public static final DeferredSupplier<SoundEvent> ADVANCED_GENERATOR_OVERLOAD =
            registerSoundEvents(GeneratorSounds.OVERLOAD_ID.getPath());
    /** The Advanced Generator's breaker trips. */
    public static final DeferredSupplier<SoundEvent> ADVANCED_GENERATOR_TRIP =
            registerSoundEvents(GeneratorSounds.TRIP_ID.getPath());
    /** Silent start event on the Processor's work edge. */
    public static final DeferredSupplier<SoundEvent> PROCESSOR_START =
            registerSoundEvents("block.processor.start");
    /** Client loop while the Processor works. */
    public static final DeferredSupplier<SoundEvent> PROCESSOR_RUN =
            registerSoundEvents("block.processor.run");
    /** Signals the end of a Processor run. */
    public static final DeferredSupplier<SoundEvent> PROCESSOR_FINISHED =
            registerSoundEvents("block.processor.finished");
    /** Signals that the Processor has lost power. */
    public static final DeferredSupplier<SoundEvent> PROCESSOR_POWER_DOWN =
            registerSoundEvents("block.processor.power_down");
    /** The Sequencer starts to work; the server plays it ({@link SequencerSounds}). */
    public static final DeferredSupplier<SoundEvent> SEQUENCER_START =
            registerSoundEvents(SequencerSounds.START_ID.getPath());
    /** The Sequencer's loop while it works; the client plays it. */
    public static final DeferredSupplier<SoundEvent> SEQUENCER_WORKING =
            registerSoundEvents(SequencerSounds.WORKING_ID.getPath());
    /** A sequencing run ends with a result; the server plays it. */
    public static final DeferredSupplier<SoundEvent> SEQUENCER_FINISHED =
            registerSoundEvents(SequencerSounds.FINISHED_ID.getPath());
    /** A synthesis job ends with a result; the server plays it. */
    public static final DeferredSupplier<SoundEvent> SEQUENCER_SYNTHESIS_FINISHED =
            registerSoundEvents(SequencerSounds.SYNTHESIS_FINISHED_ID.getPath());
    /** The Sequencer loses its power; the server plays it. */
    public static final DeferredSupplier<SoundEvent> SEQUENCER_POWER_DOWN =
            registerSoundEvents(SequencerSounds.POWER_DOWN_ID.getPath());
    /** The Sequencer's door swings open; the server plays it. */
    public static final DeferredSupplier<SoundEvent> SEQUENCER_DOOR_OPEN =
            registerSoundEvents(SequencerSounds.DOOR_OPEN_ID.getPath());
    /** The Sequencer's door swings shut; the server plays it. */
    public static final DeferredSupplier<SoundEvent> SEQUENCER_DOOR_CLOSE =
            registerSoundEvents(SequencerSounds.DOOR_CLOSE_ID.getPath());
    /** The Egg Printer starts work. */
    public static final DeferredSupplier<SoundEvent> EGG_PRINTER_START =
            registerSoundEvents(EggPrinterSounds.START_ID.getPath());
    /** The client loops this event while the Egg Printer works. */
    public static final DeferredSupplier<SoundEvent> EGG_PRINTER_PRINT =
            registerSoundEvents(EggPrinterSounds.PRINT_ID.getPath());
    /** The Egg Printer finishes a good egg. */
    public static final DeferredSupplier<SoundEvent> EGG_PRINTER_FINISHED =
            registerSoundEvents(EggPrinterSounds.FINISHED_ID.getPath());
    /** The egg breaks during the print. */
    public static final DeferredSupplier<SoundEvent> EGG_PRINTER_EGG_BREAK =
            registerSoundEvents(EggPrinterSounds.EGG_BREAK_ID.getPath());
    /** The Egg Printer lid starts to open. */
    public static final DeferredSupplier<SoundEvent> EGG_PRINTER_LID_OPEN =
            registerSoundEvents(EggPrinterSounds.LID_OPEN_ID.getPath());
    /** The Egg Printer lid starts to close. */
    public static final DeferredSupplier<SoundEvent> EGG_PRINTER_LID_CLOSE =
            registerSoundEvents(EggPrinterSounds.LID_CLOSE_ID.getPath());
    /** The Egg Printer loses power. */
    public static final DeferredSupplier<SoundEvent> EGG_PRINTER_POWER_DOWN =
            registerSoundEvents(EggPrinterSounds.POWER_DOWN_ID.getPath());
    /** The Incubator's heater starts. */
    public static final DeferredSupplier<SoundEvent> INCUBATOR_START =
            registerSoundEvents(IncubatorSounds.START_ID.getPath());
    /** The client loops this event while the Incubator works. */
    public static final DeferredSupplier<SoundEvent> INCUBATOR_HUM =
            registerSoundEvents(IncubatorSounds.HUM_ID.getPath());
    /** A player puts an egg on the Incubator's bed. */
    public static final DeferredSupplier<SoundEvent> INCUBATOR_EGG_PLACED =
            registerSoundEvents(IncubatorSounds.EGG_PLACED_ID.getPath());
    /** An egg in the Incubator is ready. */
    public static final DeferredSupplier<SoundEvent> INCUBATOR_EGG_DONE =
            registerSoundEvents(IncubatorSounds.EGG_DONE_ID.getPath());
    /** An egg in the Incubator dies. */
    public static final DeferredSupplier<SoundEvent> INCUBATOR_EGG_DIES =
            registerSoundEvents(IncubatorSounds.EGG_DIES_ID.getPath());
    /** The Incubator's folded arm turns to an egg or back to its place. */
    public static final DeferredSupplier<SoundEvent> INCUBATOR_ARM_SWING =
            registerSoundEvents(IncubatorSounds.ARM_SWING_ID.getPath());
    /** The Incubator's arm reaches out to an egg, goes across to the next one or folds. */
    public static final DeferredSupplier<SoundEvent> INCUBATOR_ARM_REACH =
            registerSoundEvents(IncubatorSounds.ARM_REACH_ID.getPath());
    /** The claw of the Incubator's arm closes on an egg or opens again. */
    public static final DeferredSupplier<SoundEvent> INCUBATOR_ARM_GRIP =
            registerSoundEvents(IncubatorSounds.ARM_GRIP_ID.getPath());
    /** The claw of the Incubator's arm turns an egg. */
    public static final DeferredSupplier<SoundEvent> INCUBATOR_ARM_TURN =
            registerSoundEvents(IncubatorSounds.ARM_TURN_ID.getPath());
    /** The Incubator lid starts to go up. */
    public static final DeferredSupplier<SoundEvent> INCUBATOR_LID_OPEN =
            registerSoundEvents(IncubatorSounds.LID_OPEN_ID.getPath());
    /** The Incubator lid starts to go down. */
    public static final DeferredSupplier<SoundEvent> INCUBATOR_LID_CLOSE =
            registerSoundEvents(IncubatorSounds.LID_CLOSE_ID.getPath());
    /** The Incubator loses power. */
    public static final DeferredSupplier<SoundEvent> INCUBATOR_POWER_DOWN =
            registerSoundEvents(IncubatorSounds.POWER_DOWN_ID.getPath());


    public static void loadClass() {
        SOUND_EVENTS.register();
    }

    private static RegistrySupplier<SoundEvent> registerSoundEvents(String name) {
        Identifier id = Identifier.fromNamespaceAndPath(Constants.MODID, name);
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

}
