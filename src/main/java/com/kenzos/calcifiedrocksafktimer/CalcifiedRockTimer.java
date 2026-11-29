
package com.kenzos.calcifiedrocksafktimer;

import net.runelite.api.coords.WorldPoint;

public class CalcifiedRockTimer
{
    private static final int DEFAULT_TICKS = 117;

    private final WorldPoint location;
    private int ticksRemaining;

    public CalcifiedRockTimer(WorldPoint location)
    {
        this.location = location;
        this.ticksRemaining = DEFAULT_TICKS;
    }

    public WorldPoint getLocation()
    {
        return location;
    }

    public int getTicksRemaining()
    {
        return ticksRemaining;
    }

    public int getSecondsRemaining()
    {
        return (ticksRemaining * 600 + 999) / 1000;
    }

    public void tick()
    {
        if (ticksRemaining > 0)
        {
            ticksRemaining--;
        }
    }

    public boolean isExpired()
    {
        return ticksRemaining <= 0;
    }
}
