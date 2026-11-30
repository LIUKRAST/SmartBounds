package net.liukrast.smartbounds.bench;

import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.HashMap;
import java.util.Map;

public class RenderCounters {
    public static final Map<String, long[]> FRAME = new HashMap<>();

    public static void record(BlockEntity blockEntity, long nanos) {
        long[] entry = FRAME.computeIfAbsent(blockEntity.getClass().getSimpleName(), k -> new long[2]);
        entry[0]++;
        entry[1] += nanos;
    }
}
