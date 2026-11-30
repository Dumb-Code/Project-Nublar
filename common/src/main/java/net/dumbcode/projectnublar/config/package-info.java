/**
 * The mod's TOML config files. {@code NublarConfig} builds both specs and has one typed getter for
 * each key; each loader entry point registers the two specs.
 * <ul>
 *   <li>{@code config/projectnublar-common.toml} (type COMMON): values that both sides read, loaded
 *       at game start and not sent to clients.</li>
 *   <li>{@code config/projectnublar-server.toml} (type SERVER): values that the server sets,
 *       loaded when a server starts and sent to each client that joins. A copy in a world's
 *       {@code serverconfig} folder overrides it for that world.</li>
 * </ul>
 * <p>
 * To add a key: define it in the {@code Common} or {@code Server} holder of {@code NublarConfig},
 * add a public static getter with Javadoc, add a row to {@code docs/config-reference.md}, and
 * extend {@code NublarConfigTest}. Pick SERVER only for a value that is read while a server runs.
 * <p>
 * The row is not optional: {@code NublarConfigTest.everyKeyHasARowInTheConfigReference} reads the
 * keys from both specs and fails when a key has no row in the table of its file, and
 * {@code everyRowOfTheConfigReferenceNamesARealKey} fails when a row names no key.
 */
package net.dumbcode.projectnublar.config;
