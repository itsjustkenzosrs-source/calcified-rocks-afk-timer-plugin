
package com.kenzos.calcifiedrocksafktimer;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;

import javax.inject.Inject;

import net.runelite.api.Client;
import net.runelite.api.Perspective;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.OverlayUtil;

public class CalcifiedRockWorldOverlay extends Overlay
{
    private static final Color TIMER_COLOR = new Color(190, 225, 255);
    private static final Font TIMER_FONT =
        new Font("SansSerif", Font.BOLD, 15);

    private final Client client;
    private final CalcifiedRocksPlugin plugin;
    private final CalcifiedRocksConfig config;

    @Inject
    public CalcifiedRockWorldOverlay(
        Client client,
        CalcifiedRocksPlugin plugin,
        CalcifiedRocksConfig config)
    {
        this.client = client;
        this.plugin = plugin;
        this.config = config;

        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_SCENE);
        setPriority(PRIORITY_HIGH);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        if (!config.showRockTimers())
        {
            return null;
        }

        Font originalFont = graphics.getFont();

        try
        {
            graphics.setFont(TIMER_FONT);

            for (CalcifiedRockTimer timer : plugin.getRockTimers())
            {
                if (timer.isExpired())
                {
                    continue;
                }

                WorldPoint rockLocation = timer.getLocation();

                LocalPoint localPoint =
                    LocalPoint.fromWorld(client, rockLocation);

                if (localPoint == null)
                {
                    continue;
                }

                String text = timer.getSecondsRemaining() + "s";

                net.runelite.api.Point canvasPoint =
                    Perspective.getCanvasTextLocation(
                        client,
                        graphics,
                        localPoint,
                        text,
                        0
                    );

                if (canvasPoint == null)
                {
                    continue;
                }

                OverlayUtil.renderTextLocation(
                    graphics,
                    canvasPoint,
                    text,
                    TIMER_COLOR
                );
            }
        }
        finally
        {
            graphics.setFont(originalFont);
        }

        return null;
    }
}
