/**
 * The mod's server-to-client payloads. Each loader registers every
 * {@code NublarPayloads.CLIENTBOUND} entry: the payload type on both sides, and the client handler
 * in its client-only code, which runs it on the client thread. A payload here holds data and its
 * stream codec only; its handler lives in {@code NublarPayloads}, so this package depends on no
 * package that sends it.
 *
 * <p>Some payloads hold their handler themselves. {@code GrowthClockPayload} holds its send too:
 * {@code NublarPayloads} may not name {@code GrowthClock}, and {@code GrowthClock} may not name a
 * payload, because each would close a new package cycle. This package names the species package of
 * {@code GrowthClock} already. {@code VehicleCorrectionPayload} gets its handler from the client
 * set-up of the vehicles, so no class outside them names a vehicle class. {@code
 * ClipPreviewPayload} gets its handler from the common client set-up, because only client code can
 * name the client's world.
 */
package net.dumbcode.projectnublar.network.s2c;
