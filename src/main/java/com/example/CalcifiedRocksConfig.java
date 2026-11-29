
package com.example;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("calcifiedrocksafktimer")
public interface CalcifiedRocksConfig extends Config
{
    @ConfigItem(
        keyName = "blueRockSparkle",
        name = "Blue-rock sparkle alert",
        description = "Show a sparkling overlay when water starts oozing from the rocks"
    )
    default boolean blueRockSparkle()
    {
        return true;
    }
}
