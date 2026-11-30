package net.liukrast.smartbounds.mixin;

import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.liukrast.smartbounds.SmartBoundsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashSet;
import java.util.Set;

@Mixin(ChainConveyorBlockEntity.class)
public abstract class ChainConveyorBlockEntityMixin extends SmartBlockEntity {
    @Shadow public Set<BlockPos> connections;

    @Unique
    private Set<BlockPos> smart_bounds$connectionsBefore = Set.of();

    public ChainConveyorBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "createRenderBoundingBox", at = @At("HEAD"), cancellable = true)
    private void createRenderBoundingBox(CallbackInfoReturnable<AABB> cir) {
        if(!SmartBoundsConfig.enabled(SmartBoundsConfig.CHAIN_CONVEYORS)) return;
        var pos = getBlockPos();
        double minX = pos.getX() - 1;
        double minY = pos.getY();
        double minZ = pos.getZ() - 1;
        double maxX = pos.getX() + 2;
        double maxY = pos.getY() + 1;
        double maxZ = pos.getZ() + 2;
        for(BlockPos offset : connections) {
            var fPos = pos.offset(offset);
            minX = Math.min(minX, fPos.getX() - 1);
            minY = Math.min(minY, fPos.getY());
            minZ = Math.min(minZ, fPos.getZ() - 1);
            maxX = Math.max(maxX, fPos.getX() + 2);
            maxY = Math.max(maxY, fPos.getY() + 1);
            maxZ = Math.max(maxZ, fPos.getZ() + 2);
        }
        cir.setReturnValue(new AABB(minX, minY, minZ, maxX, maxY, maxZ));
    }

    @Inject(method = "read", at = @At("HEAD"))
    private void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        smart_bounds$connectionsBefore = new HashSet<>(connections);
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void read$1(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        if(level != null && level.isClientSide && !smart_bounds$connectionsBefore.equals(connections))
            invalidateRenderBoundingBox();
        smart_bounds$connectionsBefore = Set.of();
    }
}
