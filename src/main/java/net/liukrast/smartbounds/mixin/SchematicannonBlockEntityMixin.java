package net.liukrast.smartbounds.mixin;

import com.simibubi.create.content.schematics.cannon.LaunchedItem;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.liukrast.smartbounds.SmartBoundsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(SchematicannonBlockEntity.class)
public abstract class SchematicannonBlockEntityMixin extends SmartBlockEntity {
    @Shadow public List<LaunchedItem> flyingBlocks;

    public SchematicannonBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "getRenderBoundingBox", at = @At("HEAD"), cancellable = true)
    private void getRenderBoundingBox(CallbackInfoReturnable<AABB> cir) {
        if(!SmartBoundsConfig.enabled(SmartBoundsConfig.SCHEMATICANNONS)) return;
        AABB box = new AABB(worldPosition).inflate(2).expandTowards(0, 1, 0);
        Vec3 start = Vec3.atCenterOf(worldPosition.above());
        for(LaunchedItem launched : flyingBlocks) {
            if(launched.target == null) continue;
            Vec3 target = Vec3.atCenterOf(launched.target);
            Vec3 distance = target.subtract(start);
            double yDifference = target.y - start.y;
            double throwHeight = Math.sqrt(distance.lengthSqr()) * .6f + yDifference;
            double top = start.y + 3.5 + Math.max(0, Math.max(throwHeight, yDifference));
            box = box.minmax(new AABB(target, target).inflate(1)).minmax(new AABB(start.x, top, start.z, start.x, top, start.z));
        }
        cir.setReturnValue(box);
    }
}
