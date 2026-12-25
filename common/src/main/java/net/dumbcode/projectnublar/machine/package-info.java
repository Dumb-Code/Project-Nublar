/**
 * The shared machine framework. Every lab machine that moves onto it is described by one
 * {@code MachineDefinition}: a record of the footprint, the parts, the slot layout, the upgrade
 * slots, the energy buffer, the issue bits it can raise and the work sounds. The framework builds
 * the blocks, the block entities, the menu and the rules of every machine from that record.
 * <p>
 * <strong>How a machine package moves its machine onto the framework</strong>
 * <ol>
 *   <li>Build a {@link MachineDefinition} with 1 to 5 parts in placement order. Give each part
 *       its bone and shape. Supply a footprint of 1 to 12 cells and a
 *       {@link net.dumbcode.projectnublar.machine.layout.MachineLayout}. Put each of the at most
 *       3 {@link UpgradeSlot}s on an {@code ENVIRONMENT} entry. Upgrade items implement
 *       {@link MachineUpgrade}.</li>
 *   <li>Extend {@link MachineBlockEntity}. Supply the {@link MachineTask}s through
 *       {@code createTasks()}, report machine-specific faults through {@code findIssues()},
 *       and register the blocks, block entities and part items through {@link MachineRegistration}.
 *       Keep any machine-specific rendered fields in sync with the client. Override
 *       {@code hasStaticModel()} to return false when the renderer must draw the model even
 *       at rest, as for the Processor. Override {@code hasScreens()} for a static model that
 *       gives way to the renderer during power motion or while a powered job holds progress.
 *       The master syncs the last power edge through {@code powerFlipGameTime()}. The time is
 *       transient and starts at {@code NO_POWER_FLIP} when the master is created or loaded.
 *       Use {@code prepareInputs()} to handle pending inputs
 *       on the server before dirty task rules are checked. The Processor uses it to empty a
 *       water bucket when the tank can take the full bucket.</li>
 *   <li>Extend {@link MachineMenu} and return the subclass from the master's {@code createMenu}.
 *       Extend {@code MachineScreen} and {@code MachineRenderer}; see
 *       {@link net.dumbcode.projectnublar.client.machine}. The menu reports when it opens and
 *       closes. The master counts viewers on the server and syncs the screen-open flag, its flip
 *       time and the door angle at the flip. A renderer can use those values to draw a door
 *       swing.</li>
 *   <li>Supply the machine's model and textures through {@code MachineLook}. An optional glow
 *       mask draws the lit parts of an assembled, powered machine. Give the idle block model its
 *       own lit and unlit looks if it has lights.</li>
 *   <li>Supply {@code bestUpgrades} in upgrade-slot order for the registered creative pair.
 *       Both items place all parts with full energy. The max-upgraded item also installs the
 *       supplied upgrades. Pick block returns the plain assembled item from any cell, even for
 *       an unfinished machine. Use {@code onCreativePlace} for any extra setup, and provide a
 *       {@code rig} hook that prepares a placed machine to run a job for
 *       {@code /projectnublar machine rig <machine>}.</li>
 *   <li>Add a GameTest for the machine's update-tag round trip. Use
 *       {@code MachineFrameworkGameTests.assertUpdateTagRoundTrip}
 *       to read every rendered field from the original and a fresh block entity on both loaders.</li>
 *   <li>Remove the converted block from the old energy registration in
 *       {@code TeamRebornEnergySwitch}. The framework
 *       registers storage on the master and forwards access from its part cells.</li>
 * </ol>
 * <p>Any cell that touches a conduit or generator connects the master as an endpoint. The master
 * implements {@link net.dumbcode.projectnublar.power.api.PowerConsumer}. It reports rated draw
 * and accepts energy through its buffer. It reports changes through
 * {@link net.dumbcode.projectnublar.power.api.PowerHooks}. The master saves its last line state,
 * the outside feed flag and one count for work on stored charge and idle ticks on a dark line.
 * An outside feed lets the machine use its charge as if no Nublar line reached it. After the
 * grace expires a waiting job keeps its rated draw but sleeps until a change wakes it. The
 * Incubator still counts stalled eggs. After 60 dark ticks the Sequencer and Egg Printer use
 * their still models unless the printer needs to show an egg.
 *
 * <p>A dye colours the selected area of a finished machine. A wet sponge clears that colour.
 * Override {@code takesDye()} to accept these tools. Override {@code dyeZone()} to select the
 * body or glass from the local click position. The framework syncs the colours, and each machine
 * saves its own colours.
 *
 * <p>A machine can hold a steady pose, such as a lowered platform under a finished egg.
 * Override {@code beforeEdges()} to update pose data before render and sync checks.
 * Override {@code holdsPose()} to keep the renderer active and {@code poseMoves()} to request
 * another edge check during motion.
 *
 * <p>An egg can resume at its saved progress. {@code MachineTask.startAt(progressTicks)} clamps
 * the progress to zero through one tick before completion and marks a restart. Override
 * {@code taskAdvanced(taskIndex)} to count each paid advance, including the last tick. The hook
 * runs immediately before the task advances. Override {@code needsTick(gameTime)} to request an
 * edge check while the machine waits. That request alone neither changes the look nor sends a
 * sync.
 *
 * <p>A machine can have values of its own on its block state, such as a light level. Extend
 * {@link MachineBlock}, add the property and its default value, and give the constructor to
 * {@code MachineRegistration.register} as a {@link MachineBlockFactory}. Override
 * {@code adjustLook()} to set the value; the block changes only when the value does. The game
 * reads a state's light once, when it makes the state, so a light level from a config must be the
 * value of the property itself.
 *
 * <p>Incubator containers raise the plant matter limit. The bulb tier selects the Incubator's own
 * draw key. {@link UpgradeKind#BULB} and {@link UpgradeKind#CONTAINER} leave the shared run cost
 * unchanged.
 *
 * <p>The loaders install the lookup for linked-machine tabs through {@link MachineNetworks}.
 * The machine package uses the lookup and the contracts in {@code power.api}.
 * <p>
 * The sub-packages {@code machine.layout} (the slot layout) and {@code machine.rule} (the pure
 * rules) never import this package. This package uses them, not the other way round.
 */
package net.dumbcode.projectnublar.machine;
