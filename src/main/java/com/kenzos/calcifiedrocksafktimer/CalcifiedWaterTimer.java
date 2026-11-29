
package com.kenzos.calcifiedrocksafktimer;

public class CalcifiedWaterTimer
{
    private static final int DEFAULT_TICKS = 50;

    private int ticksRemaining;

    public void start()
    {
        ticksRemaining = DEFAULT_TICKS;
    }

    public void tick()
    {
        if (ticksRemaining > 0)
        {
            ticksRemaining--;
        }
    }

    public int getSecondsRemaining()
    {
        return (ticksRemaining * 600 + 999) / 1000;
    }

    public boolean isActive()
    {
        return ticksRemaining > 0;
    }

    public void reset()
    {
        ticksRemaining = 0;
    }
}
