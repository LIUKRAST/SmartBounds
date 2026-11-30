package net.liukrast.smartbounds;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(value = SmartBounds.MOD_ID, dist = Dist.CLIENT)
public class SmartBounds {
    public static final String MOD_ID = "smart_bounds";

    public SmartBounds(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, SmartBoundsConfig.SPEC);
    }
}
