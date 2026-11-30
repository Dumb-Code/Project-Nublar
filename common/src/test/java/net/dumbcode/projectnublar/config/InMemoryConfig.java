package net.dumbcode.projectnublar.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import net.neoforged.fml.config.IConfigSpec;

/**
 * A loaded config file held in memory, for {@code ModConfigSpec.acceptConfig} in tests; saving
 * does nothing. Public for the tests of other packages that load the common file.
 *
 * @param config the file's values
 */
public record InMemoryConfig(CommentedConfig config) implements IConfigSpec.ILoadedConfig {

    @Override
    public void save() {
        // Nothing to write: the test file has no disk copy.
    }
}
