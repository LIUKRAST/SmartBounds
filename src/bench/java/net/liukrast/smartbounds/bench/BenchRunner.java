package net.liukrast.smartbounds.bench;

import com.mojang.logging.LogUtils;
import dev.engine_room.flywheel.api.backend.BackendManager;
import dev.engine_room.flywheel.impl.NeoForgeFlwConfig;
import net.liukrast.smartbounds.SmartBoundsConfig;
import net.liukrast.smartbounds.bench.mixin.CachedRenderBBBlockEntityInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

public class BenchRunner {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String WORLD = "sbbench";
    private static final int WARMUP_FRAMES = 30;
    private static final int MEASURE_FRAMES = 150;
    private static final List<ModConfigSpec.BooleanValue> OPTIONS = List.of(
            SmartBoundsConfig.MECHANICAL_ARMS, SmartBoundsConfig.BELTS, SmartBoundsConfig.CHAIN_CONVEYORS,
            SmartBoundsConfig.FACTORY_PANELS, SmartBoundsConfig.FROGPORTS, SmartBoundsConfig.PSI_AND_DEPLOYERS,
            SmartBoundsConfig.ROLLERS, SmartBoundsConfig.EJECTORS, SmartBoundsConfig.TRACKS,
            SmartBoundsConfig.SCHEMATICANNONS);

    private record View(String name, Vec3 offset, float yaw, float pitch) {}

    private static final List<View> VIEWS = List.of(
            new View("above_s", new Vec3(0, 12, 0), 0, 35),
            new View("above_w", new Vec3(0, 12, 0), 90, 35),
            new View("above_n", new Vec3(0, 12, 0), 180, 35),
            new View("above_e", new Vec3(0, 12, 0), 270, 35),
            new View("facing", new Vec3(0, 6, 30), 180, 10),
            new View("behind", new Vec3(0, 6, 30), 0, 10));

    private interface Step {
        default void start() {}
        boolean done();
    }

    private record Result(String backend, String scene, String mode, String view, int frames, long frameNanos, Map<String, long[]> perClass) {
        long calls() { return perClass.values().stream().mapToLong(v -> v[0]).sum(); }
        long nanos() { return perClass.values().stream().mapToLong(v -> v[1]).sum(); }
    }

    private final Minecraft mc = Minecraft.getInstance();
    private final List<Step> steps = new ArrayList<>();
    private final List<Result> results = new ArrayList<>();
    private int index = -1;
    private boolean worldRequested;

    private View heldView;
    private Vec3 heldOrigin;

    private String backend = "", scene = "", mode = "", view = "";
    private int warmup, frames;
    private boolean measuring;
    private long frameNanos, lastFrameStart;
    private Map<String, long[]> perClass = new TreeMap<>();

    @SubscribeEvent
    public void onClientTick(ClientTickEvent.Post event) {
        if(!worldRequested) {
            if(mc.screen instanceof TitleScreen) {
                worldRequested = true;
                createWorld();
            }
            return;
        }
        if(index < 0) {
            if(mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
            setup();
            plan();
            next();
            return;
        }
        holdCamera();
        if(index < steps.size() && steps.get(index).done()) next();
    }

    @SubscribeEvent
    public void onFramePre(RenderFrameEvent.Pre event) {
        long now = System.nanoTime();
        if(measuring && warmup <= 0 && lastFrameStart != 0) frameNanos += now - lastFrameStart;
        lastFrameStart = now;
        RenderCounters.FRAME.clear();
        holdCamera();
    }

    @SubscribeEvent
    public void onFramePost(RenderFrameEvent.Post event) {
        if(!measuring) return;
        if(warmup > 0) {
            warmup--;
            return;
        }
        RenderCounters.FRAME.forEach((name, v) -> {
            long[] total = perClass.computeIfAbsent(name, k -> new long[2]);
            total[0] += v[0];
            total[1] += v[1];
        });
        frames++;
    }

    private void createWorld() {
        Path save = mc.gameDirectory.toPath().resolve("saves").resolve(WORLD);
        if(Files.exists(save)) {
            try(Stream<Path> walk = Files.walk(save)) {
                walk.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            } catch(IOException e) {
                throw new RuntimeException(e);
            }
        }
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        var settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules, WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(0L, false, false),
                access -> access.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                mc.screen);
    }

    private void setup() {
        mc.options.renderDistance().set(8);
        mc.options.framerateLimit().set(260);
        mc.options.enableVsync().set(false);
        mc.options.pauseOnLostFocus = false;
        mc.options.hideGui = true;
        LOGGER.info("SB-BENCH framebuffer {}x{}", mc.getWindow().getWidth(), mc.getWindow().getHeight());
        var server = mc.getSingleplayerServer();
        server.execute(() -> server.overworld().setDayTime(6000));
    }

    private void plan() {
        String filter = System.getProperty("sb.bench.scenes", "all");
        Set<String> wanted = filter.equals("all") ? null : new HashSet<>(Arrays.asList(filter.split(",")));
        Set<String> built = new HashSet<>();
        for(boolean flywheel : new boolean[]{true, false}) {
            String backendName = flywheel ? "flywheel" : "off";
            steps.add(new Step() {
                int wait = 60;
                public void start() {
                    backend = backendName;
                    NeoForgeFlwConfig.INSTANCE.client.backend.set(flywheel ? "DEFAULT" : "flywheel:off");
                    mc.levelRenderer.allChanged();
                }
                public boolean done() {
                    if(--wait > 0) return false;
                    LOGGER.info("SB-BENCH backend {} -> isBackendOn={}", backendName, BackendManager.isBackendOn());
                    return true;
                }
            });
            for(int i = 0; i < BenchScenes.ALL.size(); i++) {
                var sceneDef = BenchScenes.ALL.get(i);
                if(wanted != null && !wanted.contains(sceneDef.name())) continue;
                int groundY = mc.level.getMinBuildHeight() + 4;
                BlockPos origin = new BlockPos(1000 + i * 512, groundY, 0);
                Vec3 center = Vec3.atBottomCenterOf(origin);
                steps.add(waitTicks(() -> {
                    scene = sceneDef.name();
                    heldOrigin = center;
                    heldView = VIEWS.get(0);
                    var server = mc.getSingleplayerServer();
                    server.execute(() -> server.getPlayerList().getPlayers().getFirst()
                            .teleportTo(server.overworld(), center.x, center.y + 12, center.z, 0, 35));
                }, 60));
                if(built.add(sceneDef.name())) {
                    steps.add(onServer(level -> sceneDef.build().accept(level, origin)));
                    steps.add(waitTicks(() -> {}, 20));
                    steps.add(onServer(level -> sceneDef.afterBuild().accept(level, origin)));
                    steps.add(waitTicks(() -> {}, 60));
                }
                for(boolean smart : new boolean[]{false, true}) {
                    String modeName = smart ? "smart" : "create";
                    steps.add(waitTicks(() -> {
                        mode = modeName;
                        OPTIONS.forEach(option -> option.set(smart));
                        invalidateAll();
                    }, 5));
                    for(View v : VIEWS) {
                        steps.add(waitTicks(() -> heldView = v, 5));
                        steps.add(measure(v));
                    }
                }
            }
        }
        steps.add(new Step() {
            public void start() { finish(); }
            public boolean done() { return false; }
        });
    }

    private Step waitTicks(Runnable action, int ticks) {
        return new Step() {
            int wait = ticks;
            public void start() { action.run(); }
            public boolean done() { return --wait <= 0; }
        };
    }

    private Step onServer(java.util.function.Consumer<net.minecraft.server.level.ServerLevel> action) {
        return new Step() {
            CompletableFuture<Void> future;
            public void start() {
                var server = mc.getSingleplayerServer();
                future = server.submit(() -> action.accept(server.overworld()));
            }
            public boolean done() {
                if(!future.isDone()) return false;
                future.join();
                return true;
            }
        };
    }

    private Step measure(View v) {
        return new Step() {
            public void start() {
                view = v.name();
                perClass = new TreeMap<>();
                frames = 0;
                frameNanos = 0;
                warmup = WARMUP_FRAMES;
                lastFrameStart = 0;
                measuring = true;
            }
            public boolean done() {
                if(frames < MEASURE_FRAMES) return false;
                measuring = false;
                results.add(new Result(backend, scene, mode, view, frames, frameNanos, perClass));
                var r = results.getLast();
                LOGGER.info(String.format(Locale.ROOT, "SB-BENCH %s %s %s %s frame=%.3fms ber_calls=%.1f ber=%.3fms",
                        r.backend, r.scene, r.mode, r.view, r.frameNanos / 1e6 / r.frames, (double) r.calls() / r.frames, r.nanos() / 1e6 / r.frames));
                return true;
            }
        };
    }

    private void next() {
        index++;
        if(index < steps.size()) steps.get(index).start();
    }

    private void holdCamera() {
        if(heldView == null || heldOrigin == null || mc.player == null) return;
        var player = mc.player;
        Vec3 pos = heldOrigin.add(heldView.offset());
        player.getAbilities().flying = true;
        player.setDeltaMovement(Vec3.ZERO);
        player.setPos(pos.x, pos.y, pos.z);
        player.xo = player.xOld = pos.x;
        player.yo = player.yOld = pos.y;
        player.zo = player.zOld = pos.z;
        player.setYRot(heldView.yaw());
        player.setXRot(heldView.pitch());
        player.yRotO = heldView.yaw();
        player.xRotO = heldView.pitch();
        player.setYHeadRot(heldView.yaw());
        player.yHeadRotO = heldView.yaw();
    }

    private void invalidateAll() {
        var level = mc.level;
        int radius = mc.options.getEffectiveRenderDistance() + 1;
        int cx = mc.player.chunkPosition().x, cz = mc.player.chunkPosition().z;
        for(int x = cx - radius; x <= cx + radius; x++) {
            for(int z = cz - radius; z <= cz + radius; z++) {
                var chunk = level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
                if(chunk == null) continue;
                for(BlockEntity be : chunk.getBlockEntities().values())
                    if((Object) be instanceof CachedRenderBBBlockEntityInvoker invoker) invoker.smart_bounds_bench$invalidate();
            }
        }
    }

    private void finish() {
        List<String> lines = new ArrayList<>();
        lines.add("backend,scene,mode,view,block_entity,frames,frame_ms,ber_calls_per_frame,ber_ms_per_frame");
        for(Result r : results) {
            lines.add(String.format(Locale.ROOT, "%s,%s,%s,%s,TOTAL,%d,%.4f,%.2f,%.4f", r.backend, r.scene, r.mode, r.view, r.frames,
                    r.frameNanos / 1e6 / r.frames, (double) r.calls() / r.frames, r.nanos() / 1e6 / r.frames));
            r.perClass.forEach((name, v) -> lines.add(String.format(Locale.ROOT, "%s,%s,%s,%s,%s,%d,,%.2f,%.4f", r.backend, r.scene, r.mode, r.view, name, r.frames,
                    (double) v[0] / r.frames, v[1] / 1e6 / r.frames)));
        }
        Map<String, double[]> summary = new LinkedHashMap<>();
        for(Result r : results) {
            double[] s = summary.computeIfAbsent(r.backend + " " + r.scene + " " + r.mode, k -> new double[4]);
            s[0] += r.frameNanos / 1e6 / r.frames;
            s[1] += (double) r.calls() / r.frames;
            s[2] += r.nanos() / 1e6 / r.frames;
            s[3]++;
        }
        summary.forEach((key, s) -> LOGGER.info(String.format(Locale.ROOT, "SB-BENCH SUMMARY %-40s frame=%.3fms ber_calls=%.1f ber=%.3fms",
                key, s[0] / s[3], s[1] / s[3], s[2] / s[3])));
        try {
            Files.write(mc.gameDirectory.toPath().resolve("smart-bounds-bench.csv"), lines);
        } catch(IOException e) {
            LOGGER.error("SB-BENCH could not write results", e);
        }
        LOGGER.info("SB-BENCH done");
        mc.stop();
    }
}
