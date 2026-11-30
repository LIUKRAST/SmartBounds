package net.liukrast.smartbounds.mixin;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.logistics.depot.EjectorBlockEntity;
import com.simibubi.create.content.logistics.depot.EntityLauncher;
import net.liukrast.smartbounds.SmartBoundsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EjectorBlockEntity.class)
public abstract class EjectorBlockEntityMixin extends KineticBlockEntity {
    @Shadow EntityLauncher launcher;

    @Shadow public abstract Vec3 getLaunchedItemLocation(float time);

    @Unique
    private AABB smart_bounds$box;
    @Unique
    private int smart_bounds$horizontal, smart_bounds$vertical;
    @Unique
    private BlockState smart_bounds$state;

    public EjectorBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Inject(method = "getRenderBoundingBox", at = @At("HEAD"), cancellable = true)
    private void getRenderBoundingBox(CallbackInfoReturnable<AABB> cir) {
        if(!SmartBoundsConfig.enabled(SmartBoundsConfig.EJECTORS)) return;
        int horizontal = launcher.getHorizontalDistance();
        int vertical = launcher.getVerticalDistance();
        if(smart_bounds$box == null || smart_bounds$horizontal != horizontal || smart_bounds$vertical != vertical || smart_bounds$state != getBlockState()) {
            AABB box = new AABB(worldPosition).expandTowards(0, 1, 0);
            int ticks = (int) Math.ceil(launcher.getTotalFlyingTicks());
            for(int t = 0; t <= ticks; t++)
                box = box.minmax(AABB.unitCubeFromLowerCorner(getLaunchedItemLocation(t).subtract(0.5, 0.5, 0.5)));
            smart_bounds$box = box.inflate(0.5);
            smart_bounds$horizontal = horizontal;
            smart_bounds$vertical = vertical;
            smart_bounds$state = getBlockState();
        }
        cir.setReturnValue(smart_bounds$box);
    }
}
