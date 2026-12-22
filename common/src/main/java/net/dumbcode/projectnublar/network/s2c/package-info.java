/**
 * The mod's server-to-client payloads. Each loader registers every
 * {@code NublarPayloads.CLIENTBOUND} entry: the payload type on both sides, and the client handler
 * in its client-only code, which runs it on the client thread. A payload here holds data and its
 * stream codec only; its handler lives in {@code NublarPayloads}, so this package depends on no
 * package that sends it.
 *
 * <p>{@code GrowthClockPayload} is the one exception: it holds its handler and its send.
 * {@code NublarPayloads} may not name {@code GrowthClock}, and {@code GrowthClock} may not name a
 * payload, because each would close a new package cycle. This package names the species package of
 * {@code GrowthClock} already.
 */
package net.dumbcode.projectnublar.network.s2c;
