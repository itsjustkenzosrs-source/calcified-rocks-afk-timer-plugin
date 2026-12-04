
package com.kenzos.calcifiedrocksafktimer;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup("calcifiedrocksafktimer")
public interface CalcifiedRocksConfig extends Config
{
    @ConfigItem(
        keyName = "blueRockSparkle",
        name = "Water event alerts",
        description = "Enable or disable all water event alerts"
    )
    default boolean blueRockSparkle()
    {
        return true;
    }

    @ConfigItem(
        keyName = "miningOverlay",
        name = "Mining screen overlay",
        description = "Show the mining countdown overlay when mining with the mouse outside RuneLite"
    )
    default boolean miningOverlay()
    {
        return true;
    }

    @ConfigItem(
        keyName = "miningInfobox",
        name = "Mining timer infobox",
        description = "Show the mining countdown in an infobox when the mouse is over RuneLite"
    )
    default boolean miningInfobox()
    {
        return true;
    }

    @ConfigItem(
        keyName = "waterOverlay",
        name = "Water event overlay",
        description = "Show the water event alert on the screen when the overlay is active"
    )
    default boolean waterOverlay()
    {
        return true;
    }

    @ConfigItem(
        keyName = "waterInfobox",
        name = "Water event infobox",
        description = "Show the water event alert in an infobox"
    )
    default boolean waterInfobox()
    {
        return true;
    }

    @ConfigItem(
        keyName = "showRockTimers",
        name = "Show timers above rocks",
        description = "Display individual countdowns above each calcified rock in the game world"
    )
    default boolean showRockTimers()
    {
        return true;
    }

    @ConfigItem(
        keyName = "rockProximityTiles",
        name = "Rock proximity distance",
        description = "Maximum distance from a calcified rock for its mining display to appear"
    )
    default int rockProximityTiles()
    {
        return 2;
    }

    @ConfigItem(
        keyName = "overlayOpacity",
        name = "Overlay opacity",
        description = "Controls how dark the overlay appears (10 to 85)"
    )
    default int overlayOpacity()
    {
        return 45;
    }

    @ConfigItem(
        keyName = "floatingDesktopTimer",
        name = "External floating timer",
        description = "Show a movable, always-on-top desktop timer window with a red flash when the rock timer expires"
    )
    default boolean floatingDesktopTimer()
    {
        return false;
    }

    @ConfigItem(
        keyName = "hideOnHover",
        name = "Switch display on mouse hover",
        description = "Automatically switch from the screen overlay to infoboxes when the mouse enters RuneLite"
    )
    default boolean hideOnHover()
    {
        return true;
    }
}
