package net.liukrast.smartbounds.bench.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.liukrast.smartbounds.bench.RenderCounters;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BlockEntityRenderDispatcher.class)
public class BlockEntityRenderDispatcherMixin {
    @WrapMethod(method = "render")
    private void render(BlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, Operation<Void> original) {
        long start = System.nanoTime();
        original.call(blockEntity, partialTick, poseStack, bufferSource);
        RenderCounters.record(blockEntity, System.nanoTime() - start);
    }
}
