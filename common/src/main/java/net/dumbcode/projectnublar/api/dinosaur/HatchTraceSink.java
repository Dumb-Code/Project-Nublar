package net.dumbcode.projectnublar.api.dinosaur;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.NublarConfig;

/** Receives completed hatches on the server thread. Check the switch before building a trace. */
public interface HatchTraceSink {
    /** Reads the live server setting for each hatch and logs one line per enabled hatch. */
    HatchTraceSink LOG =
            new HatchTraceSink() {
                @Override
                public boolean enabled() {
                    return NublarConfig.hatchTrace();
                }

                @Override
                public void accept(HatchTrace trace) {
                    Constants.LOG.info("{}", trace.line());
                }
            };

    /** Returns whether the next successful hatch needs a trace. */
    boolean enabled();

    /** Receives one trace after the baby has been added and the egg removed. */
    void accept(HatchTrace trace);
}
