/**
 * The shared machine framework. Every lab machine that moves onto it is described by one
 * {@code MachineDefinition}: a record of the footprint, the parts, the slot layout, the upgrade
 * slots, the energy buffer, the issue bits it can raise and the work sounds. The framework builds
 * the blocks, the block entities, the menu and the rules of every machine from that record.
 * <p>
 * A machine package supplies:
 * <ul>
 *   <li>its definition, built with {@code MachineDefinition.builder}: 1 to 5 parts in placing
 *       order (each with its bone and shape), a footprint of 1 to 12 cells, a
 *       {@code MachineLayout} and at most 3 {@code UpgradeSlot}s, each on an
 *       {@code ENVIRONMENT} entry of the layout;</li>
 *   <li>its upgrade items, which implement {@code MachineUpgrade}, so this package never imports
 *       an item class;</li>
 *   <li>its own block entity subclass, with its tasks and the issues it finds.</li>
 * </ul>
 * <p>
 * The sub-packages {@code machine.layout} (the slot layout) and {@code machine.rule} (the pure
 * rules) never import this package. This package uses them, not the other way round.
 */
package net.dumbcode.projectnublar.machine;
