package net.dumbcode.projectnublar.block.api.fence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class EnumConnectionTypeTest {
    private final Locale original = Locale.getDefault();

    @AfterEach
    void restoreLocale() {
        Locale.setDefault(original);
    }

    @Test
    void withTurkishAndAzerbaijaniAsDefaultEveryIdIsTheSameAsInEnglish() {
        Locale.setDefault(Locale.ENGLISH);
        for (EnumConnectionType type : EnumConnectionType.values()) {
            String file =
                    switch (type) {
                        case LOW_SECURITY -> "low_security_electric_fence_pole.png";
                        case HIGH_SECURITY -> "high_security_electric_fence_pole.png";
                    };
            String expected = "projectnublar:textures/blocks/" + file;
            assertEquals(expected, type.getRegistryName().toString());
            for (Locale locale : List.of(Locale.of("tr"), Locale.of("az"))) {
                Locale.setDefault(locale);
                assertEquals(expected, EnumConnectionType.registryName(type.name()).toString());
            }
        }
    }
}
