package net.liukrast.smartbounds.bench;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = "smart_bounds_bench", dist = Dist.CLIENT)
public class SmartBoundsBench {
    public SmartBoundsBench() {
        if(Boolean.getBoolean("sb.bench")) NeoForge.EVENT_BUS.register(new BenchRunner());
    }
}
