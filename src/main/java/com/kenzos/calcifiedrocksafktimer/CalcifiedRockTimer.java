
package com.kenzos.calcifiedrocksafktimer;

import net.runelite.api.coords.WorldPoint;

public class CalcifiedRockTimer
{
    private static final int DEFAULT_TICKS = 117;

    private final WorldPoint location;
    private int ticksRemaining;
    private boolean started;

    public CalcifiedRockTimer(WorldPoint location)
    {
        this.location = location;
        this.ticksRemaining = DEFAULT_TICKS;
        this.started = false;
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

    public void start()
    {
        if (!started || ticksRemaining <= 0)
        {
            ticksRemaining = DEFAULT_TICKS;
        }

        started = true;
    }

    public void tick()
    {
        if (started && ticksRemaining > 0)
        {
            ticksRemaining--;
        }
    }

    public boolean isStarted()
    {
        return started;
    }

    public boolean isExpired()
    {
        return !started || ticksRemaining <= 0;
    }
}
