package com.vorian;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ModMenuTranslationsTest {
    @Test void descriptionsFromTheFabricDistributionArePackagedInBothLocales() throws IOException {
        for (String locale : new String[] {"es_ar", "tt_ru"}) {
            String path = "/assets/player_animation_library/lang/" + locale + ".json";
            try (var stream = getClass().getResourceAsStream(path)) {
                assertNotNull(stream, path);
                var keys = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
                String description = keys.get("modmenu.descriptionTranslation.player_animation_library").getAsString();
                assertFalse(description.isBlank());
                assertFalse(description.contains("\uFFFD"));
            }
        }
    }
}
