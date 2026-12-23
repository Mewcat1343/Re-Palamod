package net.mew.repalamod.config;

import java.util.List;

public final class ProfileSchema {
    private ProfileSchema() {}

    public static final String ERA_CLASSIC = "classic";
    public static final List<String> ERAS = List.of(ERA_CLASSIC);

    public static final String MOD_CORRUPTION = "corruption";
    public static final String MOD_ORDER_VS_CHAOS = "order_vs_chaos";
    public static final String MOD_BADLANDS = "badlands";
    public static final List<String> MODULES = List.of(MOD_CORRUPTION, MOD_ORDER_VS_CHAOS, MOD_BADLANDS);
}