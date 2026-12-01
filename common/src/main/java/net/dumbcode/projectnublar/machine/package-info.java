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
 *       Keep any machine-specific rendered fields in sync with the client.</li>
 *   <li>Extend {@link MachineMenu} and return the subclass from the master's {@code createMenu}.
 *       Use the corresponding screen and renderer subclasses described in
 *       {@link net.dumbcode.projectnublar.client.machine}.</li>
 *   <li>Supply {@code bestUpgrades} in upgrade-slot order for the registered creative pair.
 *       Both items place all parts with full energy. The max-upgraded item also installs the
 *       supplied upgrades. Use {@code onCreativePlace} for any extra setup, and provide a
 *       {@code rig} hook that prepares a placed machine to run a job for
 *       {@code /projectnublar machine rig <machine>}.</li>
 *   <li>Add a GameTest for the machine's update-tag round trip. Use
 *       {@code MachineFrameworkGameTests.assertUpdateTagRoundTrip}
 *       to read every rendered field from the original and a fresh block entity on both loaders.</li>
 *   <li>Remove the converted block from the old energy registrations in
 *       {@code NeoForgeMachineEnergy} and {@code TeamRebornEnergySwitch}. The framework
 *       registers storage on the master and forwards access from its part cells.</li>
 * </ol>
 * <p>
 * The sub-packages {@code machine.layout} (the slot layout) and {@code machine.rule} (the pure
 * rules) never import this package. This package uses them, not the other way round.
 */
package net.dumbcode.projectnublar.machine;
