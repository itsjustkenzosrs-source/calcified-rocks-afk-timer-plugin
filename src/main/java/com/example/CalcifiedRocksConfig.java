
package com.kenzos.calcifiedrocksafktimer;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("calcifiedrocksafktimer")
public interface CalcifiedRocksConfig extends Config
{
    @ConfigItem(
        keyName = "blueRockSparkle",
        name = "Blue-rock sparkle alert",
        description = "Show a sparkling alert when water starts oozing from the rocks"
    )
    default boolean blueRockSparkle()
    {
        return true;
    }

    @ConfigItem(
        keyName = "overlayOpacity",
        name = "Overlay opacity",
        description = "Controls how dark the sheer overlay appears (10 to 85)"
    )
    default int overlayOpacity()
    {
        return 45;
    }

    @ConfigItem(
        keyName = "hideOnHover",
        name = "Hide overlay on hover",
        description = "Hide the overlay while your mouse is over the RuneLite client"
    )
    default boolean hideOnHover()
    {
        return true;
    }
}
