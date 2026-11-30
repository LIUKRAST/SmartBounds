package net.liukrast.smartbounds.mixin;

import com.simibubi.create.content.logistics.packagePort.PackagePortBlockEntity;
import com.simibubi.create.content.logistics.packagePort.PackagePortTarget;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportBlockEntity;
import net.liukrast.smartbounds.SmartBoundsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FrogportBlockEntity.class)
public abstract class FrogPortBlockEntityMixin extends PackagePortBlockEntity {
    @Unique
    private PackagePortTarget smart_bounds$boxTarget;
    @Unique
    private AABB smart_bounds$box;

    public FrogPortBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "getRenderBoundingBox", at = @At("HEAD"), cancellable = true)
    private void getRenderBoundingBox(CallbackInfoReturnable<AABB> cir) {
        if(!SmartBoundsConfig.enabled(SmartBoundsConfig.FROGPORTS)) return;
        if(smart_bounds$box != null && smart_bounds$boxTarget == target) {
            cir.setReturnValue(smart_bounds$box);
            return;
        }
        AABB box = new AABB(worldPosition).expandTowards(0, 1, 0);
        if(target != null) {
            Vec3 location = target.getExactTargetLocation(this, level, worldPosition);
            if(location == Vec3.ZERO) {
                cir.setReturnValue(box);
                return;
            }
            box = box.minmax(new AABB(BlockPos.containing(location))).inflate(0.5);
        }
        smart_bounds$boxTarget = target;
        smart_bounds$box = box;
        cir.setReturnValue(box);
    }
}
