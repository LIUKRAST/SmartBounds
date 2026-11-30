package net.liukrast.smartbounds;

import net.minecraft.core.BlockPos;
import net.neoforged.fml.ModList;

public interface PanelPathTracker {
    static boolean extraConnectionsPossible() {
        return Holder.EXTRA_CONNECTIONS;
    }

    void smart_bounds$pathRendered(BlockPos source);

    void smart_bounds$renderFinished();

    final class Holder {
        private static final boolean EXTRA_CONNECTIONS = ModList.get().isLoaded("deployer");
    }
}
