package net.liukrast.smartbounds;

import net.neoforged.neoforge.common.ModConfigSpec;

public class SmartBoundsConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static {
        BUILDER.comment("Each option enables the smaller render bounds of one Create block.",
                "Turn one off if something from that block disappears while still on screen. Changes apply to blocks loaded afterwards.");
    }

    public static final ModConfigSpec.BooleanValue MECHANICAL_ARMS = option("mechanicalArms");
    public static final ModConfigSpec.BooleanValue BELTS = option("belts");
    public static final ModConfigSpec.BooleanValue CHAIN_CONVEYORS = option("chainConveyors");
    public static final ModConfigSpec.BooleanValue FACTORY_PANELS = option("factoryPanels");
    public static final ModConfigSpec.BooleanValue FROGPORTS = option("frogports");
    public static final ModConfigSpec.BooleanValue PSI_AND_DEPLOYERS = option("psiAndDeployers");
    public static final ModConfigSpec.BooleanValue ROLLERS = option("rollers");
    public static final ModConfigSpec.BooleanValue EJECTORS = option("ejectors");
    public static final ModConfigSpec.BooleanValue TRACKS = option("tracks");
    public static final ModConfigSpec.BooleanValue SCHEMATICANNONS = option("schematicannons");

    public static final ModConfigSpec SPEC = BUILDER.build();

    private static ModConfigSpec.BooleanValue option(String name) {
        return BUILDER.define(name, true);
    }

    public static boolean enabled(ModConfigSpec.BooleanValue option) {
        return !SPEC.isLoaded() || option.get();
    }
}
