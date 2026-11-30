package net.liukrast.smartbounds.bench.mixin;

import com.simibubi.create.foundation.blockEntity.CachedRenderBBBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(CachedRenderBBBlockEntity.class)
public interface CachedRenderBBBlockEntityInvoker {
    @Invoker("invalidateRenderBoundingBox")
    void smart_bounds_bench$invalidate();
}
