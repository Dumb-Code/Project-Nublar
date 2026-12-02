package net.dumbcode.projectnublar.gametest.machine;

import com.mojang.serialization.MapCodec;
import net.dumbcode.projectnublar.machine.MachineNetworkLookup;
import net.dumbcode.projectnublar.machine.MachineNetworks;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.server.level.ServerLevel;

/**
 * The GameTest environment of the tests that set the static machine network lookup
 * ({@code projectnublar:machine_network_lookup}). Its setup keeps the lookup that is set when its
 * batch starts; its teardown puts that lookup back when the batch ends, whether the batch's test
 * passed, failed, timed out or was stopped. So a test's lookup, and the test block entities and
 * level that it holds, never outlive the batch. {@code ModGameTestProvider} gives each tab test an
 * environment of this type, one instance each, because a registry refuses one value under two
 * keys. {@link TestMachineInit#ENVIRONMENT_TYPES} registers its type.
 */
public final class NetworkLookupTestEnvironment
        implements TestEnvironmentDefinition<MachineNetworkLookup> {
    /** The codec of the type; the environment has no settings. */
    static final MapCodec<NetworkLookupTestEnvironment> CODEC =
            MapCodec.unit(NetworkLookupTestEnvironment::new);

    /** Makes a network lookup environment definition; it has no settings. */
    public NetworkLookupTestEnvironment() {
    }

    /** Returns the lookup that is set when the batch starts, for the teardown. */
    @Override
    public MachineNetworkLookup setup(ServerLevel level) {
        return MachineNetworks.lookup();
    }

    /** Puts back the lookup that was set when the batch started. */
    @Override
    public void teardown(ServerLevel level, MachineNetworkLookup lookupAtStart) {
        MachineNetworks.setLookup(lookupAtStart);
    }

    @Override
    public MapCodec<NetworkLookupTestEnvironment> codec() {
        return CODEC;
    }
}
