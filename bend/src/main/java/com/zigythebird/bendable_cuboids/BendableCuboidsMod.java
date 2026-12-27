// Fabric 1.19.2 integration by Vorian, 2026-12-27.
package com.zigythebird.bendable_cuboids;

import com.zigythebird.bendable_cuboids.impl.compatibility.SkinLayersCompat;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BendableCuboidsMod implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("BendableCuboids");

    public void setupSkinLayersTransformer() {
        try {
            SkinLayersCompat.setupTransformer();
        } catch (RuntimeException | LinkageError incompatible) {
            // The upstream hook is optional. Do not mask fatal VM errors.
            LOGGER.debug("Could not install the optional skin layer transformer", incompatible);
        }
    }

    @Override public void onInitializeClient() {
        var skin = FabricLoader.getInstance().getModContainer("skinlayers3d");
        if (skin.isEmpty()) return;
        try {
            if (skin.get().getMetadata().getVersion().compareTo(Version.parse("1.7.4")) >= 0)
                setupSkinLayersTransformer();
        } catch (VersionParsingException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
