package net.liukrast.smartbounds.mixin;

import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelPosition;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.liukrast.smartbounds.PanelPathTracker;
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

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Set;

@Mixin(FactoryPanelBlockEntity.class)
public abstract class FactoryPanelBlockEntityMixin extends SmartBlockEntity implements PanelPathTracker {
    @Shadow public EnumMap<FactoryPanelBlock.PanelSlot, FactoryPanelBehaviour> panels;

    @Unique
    private Set<BlockPos> smart_bounds$connectionsBefore = Set.of();
    @Unique
    private final Set<BlockPos> smart_bounds$renderedSources = new HashSet<>();
    @Unique
    private boolean smart_bounds$rendered;

    public FactoryPanelBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Unique
    private Set<BlockPos> smart_bounds$connectedPositions() {
        Set<BlockPos> positions = new HashSet<>();
        for(var panel : panels.values()) {
            panel.targetedBy.keySet().stream().map(FactoryPanelPosition::pos).forEach(positions::add);
            positions.addAll(panel.targetedByLinks.keySet());
        }
        return positions;
    }

    @Inject(method = "createRenderBoundingBox", at = @At("HEAD"), cancellable = true)
    private void createRenderBoundingBox(CallbackInfoReturnable<AABB> cir) {
        if(!SmartBoundsConfig.enabled(SmartBoundsConfig.FACTORY_PANELS)) return;
        var pos = getBlockPos();
        double minX = pos.getX();
        double minY = pos.getY();
        double minZ = pos.getZ();
        double maxX = pos.getX() + 1;
        double maxY = pos.getY() + 1;
        double maxZ = pos.getZ() + 1;
        Set<BlockPos> positions = smart_bounds$connectedPositions();
        positions.addAll(smart_bounds$renderedSources);
        for(BlockPos fPos : positions) {
            minX = Math.min(minX, fPos.getX());
            minY = Math.min(minY, fPos.getY());
            minZ = Math.min(minZ, fPos.getZ());
            maxX = Math.max(maxX, fPos.getX() + 1);
            maxY = Math.max(maxY, fPos.getY() + 1);
            maxZ = Math.max(maxZ, fPos.getZ() + 1);
        }
        AABB box = new AABB(minX, minY, minZ, maxX, maxY, maxZ);
        cir.setReturnValue(smart_bounds$rendered || !PanelPathTracker.extraConnectionsPossible() ? box : box.minmax(new AABB(pos).inflate(8)));
    }

    @Override
    public void smart_bounds$pathRendered(BlockPos source) {
        if(smart_bounds$renderedSources.add(source) && smart_bounds$rendered)
            invalidateRenderBoundingBox();
    }

    @Override
    public void smart_bounds$renderFinished() {
        if(smart_bounds$rendered) return;
        smart_bounds$rendered = true;
        invalidateRenderBoundingBox();
    }

    @Inject(method = "read", at = @At("HEAD"))
    private void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        smart_bounds$connectionsBefore = smart_bounds$connectedPositions();
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void read$1(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        if(level != null && level.isClientSide && !smart_bounds$connectionsBefore.equals(smart_bounds$connectedPositions()))
            invalidateRenderBoundingBox();
        smart_bounds$connectionsBefore = Set.of();
    }
}
