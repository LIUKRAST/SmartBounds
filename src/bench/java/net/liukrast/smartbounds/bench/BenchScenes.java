package net.liukrast.smartbounds.bench;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.logistics.depot.EjectorBlockEntity;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.packagePort.PackagePortTarget;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportBlockEntity;
import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackBlockEntity;
import com.simibubi.create.content.trains.track.TrackMaterial;
import com.simibubi.create.content.trains.track.TrackShape;
import net.createmod.catnip.data.Couple;
import net.minecraft.world.phys.Vec3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

public class BenchScenes {
    private static final UUID NETWORK = UUID.nameUUIDFromBytes("sb-bench".getBytes());

    public record Scene(String name, BiConsumer<ServerLevel, BlockPos> build, BiConsumer<ServerLevel, BlockPos> afterBuild) {
        Scene(String name, BiConsumer<ServerLevel, BlockPos> build) {
            this(name, build, (level, origin) -> {});
        }
    }

    public static final List<Scene> ALL = List.of(
            new Scene("panels", BenchScenes::panels),
            new Scene("belts", BenchScenes::belts, BenchScenes::beltItems),
            new Scene("chains", BenchScenes::chains),
            new Scene("frogports", (level, origin) -> frogports(level, origin, true)),
            new Scene("frogports_orphan", (level, origin) -> frogports(level, origin, false)),
            new Scene("arms", (level, origin) -> grid(level, origin, 10, 3, pos -> level.setBlock(pos, AllBlocks.MECHANICAL_ARM.getDefaultState(), 3))),
            new Scene("deployers_psi", BenchScenes::deployersAndPsi),
            new Scene("rollers", (level, origin) -> grid(level, origin, 10, 3, pos -> level.setBlock(pos, AllBlocks.MECHANICAL_ROLLER.getDefaultState(), 3))),
            new Scene("ejectors", (level, origin) -> grid(level, origin, 10, 3, pos -> {
                level.setBlock(pos, AllBlocks.WEIGHTED_EJECTOR.getDefaultState(), 3);
                ((EjectorBlockEntity) level.getBlockEntity(pos)).setTarget(8, 2);
            })),
            new Scene("tracks", BenchScenes::tracks),
            new Scene("schematicannons", (level, origin) -> grid(level, origin, 10, 3, pos -> level.setBlock(pos, AllBlocks.SCHEMATICANNON.getDefaultState(), 3)))
    );

    private static void grid(ServerLevel level, BlockPos origin, int size, int spacing, java.util.function.Consumer<BlockPos> placer) {
        for(int i = 0; i < size; i++)
            for(int j = 0; j < size; j++)
                placer.accept(origin.offset((i - size / 2) * spacing, 0, (j - size / 2) * spacing));
    }

    private static void panels(ServerLevel level, BlockPos origin) {
        int size = 12;
        FactoryPanelBehaviour[][] grid = new FactoryPanelBehaviour[size][size];
        for(int i = 0; i < size; i++) {
            for(int j = 0; j < size; j++) {
                BlockPos pos = origin.offset((i - size / 2) * 3, 0, (j - size / 2) * 3);
                level.setBlock(pos, AllBlocks.FACTORY_GAUGE.getDefaultState()
                        .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR)
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH), 3);
                var be = (FactoryPanelBlockEntity) level.getBlockEntity(pos);
                be.addPanel(FactoryPanelBlock.PanelSlot.TOP_LEFT, NETWORK);
                grid[i][j] = be.panels.get(FactoryPanelBlock.PanelSlot.TOP_LEFT);
            }
        }
        for(int i = 0; i < size; i++) {
            for(int j = 0; j < size; j++) {
                if(i + 2 < size) grid[i][j].addConnection(grid[i + 2][j].getPanelPosition());
                if(j + 3 < size) grid[i][j].addConnection(grid[i][j + 3].getPanelPosition());
            }
        }
    }

    private static void belts(ServerLevel level, BlockPos origin) {
        for(int k = 0; k < 12; k++) {
            BlockPos start = origin.offset(-12, 0, (k - 6) * 3);
            BlockPos end = origin.offset(11, 0, (k - 6) * 3);
            var shaft = AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
            level.setBlock(start, shaft, 3);
            level.setBlock(end, shaft, 3);
            BeltConnectorItem.createBelts(level, start, end);
        }
    }

    private static void beltItems(ServerLevel level, BlockPos origin) {
        for(int k = 0; k < 12; k++) {
            if(!(level.getBlockEntity(origin.offset(-12, 0, (k - 6) * 3)) instanceof BeltBlockEntity belt)) continue;
            BeltBlockEntity controller = belt.isController() ? belt : belt.getControllerBE();
            if(controller == null) continue;
            for(int p = 0; p < controller.beltLength; p++) {
                var stack = new TransportedItemStack(new ItemStack(Items.IRON_INGOT));
                stack.beltPosition = p + .5f;
                controller.getInventory().addItem(stack);
            }
            controller.notifyUpdate();
        }
    }

    private static void chains(ServerLevel level, BlockPos origin) {
        int size = 6, spacing = 6;
        List<BlockPos> positions = new ArrayList<>();
        grid(level, origin, size, spacing, pos -> {
            level.setBlock(pos, AllBlocks.CHAIN_CONVEYOR.getDefaultState(), 3);
            positions.add(pos);
        });
        for(BlockPos pos : positions) {
            for(BlockPos next : List.of(pos.east(spacing), pos.south(spacing))) {
                if(!positions.contains(next)) continue;
                connect(level, pos, next);
                connect(level, next, pos);
            }
        }
    }

    private static void connect(ServerLevel level, BlockPos from, BlockPos to) {
        var conveyor = (ChainConveyorBlockEntity) level.getBlockEntity(from);
        conveyor.connections.add(to.subtract(from));
        conveyor.notifyUpdate();
    }

    private static void frogports(ServerLevel level, BlockPos origin, boolean withChains) {
        List<BlockPos> conveyors = new ArrayList<>();
        for(int i = 0; i < 6; i++) {
            BlockPos pos = origin.offset((i - 3) * 8, 0, 0);
            conveyors.add(pos);
            if(withChains) level.setBlock(pos, AllBlocks.CHAIN_CONVEYOR.getDefaultState(), 3);
        }
        if(withChains) {
            for(int i = 0; i + 1 < conveyors.size(); i++) {
                connect(level, conveyors.get(i), conveyors.get(i + 1));
                connect(level, conveyors.get(i + 1), conveyors.get(i));
            }
        }
        for(BlockPos conveyor : conveyors) {
            for(BlockPos offset : List.of(new BlockPos(2, 0, 2), new BlockPos(-2, 0, 2), new BlockPos(2, 0, -2), new BlockPos(-2, 0, -2))) {
                BlockPos pos = conveyor.offset(offset);
                level.setBlock(pos, AllBlocks.PACKAGE_FROGPORT.getDefaultState(), 3);
                var frogport = (FrogportBlockEntity) level.getBlockEntity(pos);
                frogport.target = new PackagePortTarget.ChainConveyorFrogportTarget(conveyor.subtract(pos), 0f, (BlockPos) null, false);
                frogport.notifyUpdate();
            }
        }
    }

    private static void tracks(ServerLevel level, BlockPos origin) {
        for(int i = 0; i < 5; i++) {
            for(int j = 0; j < 5; j++) {
                BlockPos a = origin.offset((i - 2) * 10 - 4, 0, (j - 2) * 10 - 4);
                BlockPos b = a.offset(8, 0, 8);
                level.setBlock(a, AllBlocks.TRACK.getDefaultState().setValue(TrackBlock.SHAPE, TrackShape.ZO).setValue(TrackBlock.HAS_BE, true), 3);
                level.setBlock(b, AllBlocks.TRACK.getDefaultState().setValue(TrackBlock.SHAPE, TrackShape.XO).setValue(TrackBlock.HAS_BE, true), 3);
                var curve = new BezierConnection(Couple.create(a, b),
                        Couple.create(Vec3.atBottomCenterOf(a).add(0, 0, .5), Vec3.atBottomCenterOf(b).add(-.5, 0, 0)),
                        Couple.create(new Vec3(0, 0, 1), new Vec3(-1, 0, 0)),
                        Couple.create(new Vec3(0, 1, 0), new Vec3(0, 1, 0)), true, false, TrackMaterial.ANDESITE);
                ((TrackBlockEntity) level.getBlockEntity(a)).addConnection(curve);
                ((TrackBlockEntity) level.getBlockEntity(b)).addConnection(curve.secondary());
            }
        }
    }

    private static void deployersAndPsi(ServerLevel level, BlockPos origin) {
        grid(level, origin, 10, 3, pos -> {
            if(pos.getZ() < origin.getZ())
                level.setBlock(pos, AllBlocks.DEPLOYER.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.UP), 3);
            else
                level.setBlock(pos, AllBlocks.PORTABLE_STORAGE_INTERFACE.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP), 3);
        });
    }
}
