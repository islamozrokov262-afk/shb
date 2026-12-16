package ru.shieldbreaker;

import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.annotation.ConfigEntry;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;

@Config(name = "shieldbreaker")
public class ShieldBreakerConfig implements ConfigData {
    @ConfigEntry.Gui.Tooltip
    public boolean enabled = true;

    @ConfigEntry.Gui.Tooltip
    public boolean unpressShield = true;

    @ConfigEntry.Gui.Tooltip
    public boolean breakShield = true;

    @ConfigEntry.BoundedDiscrete(min = 1, max = 6)
    public float maxDistance = 3.5f;

    @ConfigEntry.BoundedDiscrete(min = 1, max = 360)
    public float fov = 360.0f;

    public static void init() {
        AutoConfig.register(ShieldBreakerConfig.class, GsonConfigSerializer::new);
    }

    public static ShieldBreakerConfig get() {
        return AutoConfig.getConfigHolder(ShieldBreakerConfig.class).getConfig();
    }
}
