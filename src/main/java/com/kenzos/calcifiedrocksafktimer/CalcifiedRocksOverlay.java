
package com.kenzos.calcifiedrocksafktimer;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.inject.Inject;

import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

public class CalcifiedRocksOverlay extends Overlay
{
    private static final int CAM_TORUM_REGION = 6037;

    private static final Color DARK_OVERLAY = new Color(17, 12, 22);
    private static final Color PINK = new Color(245, 190, 220);
    private static final Color PALE_PINK = new Color(255, 225, 240);
    private static final Color BLUE = new Color(100, 190, 255);
    private static final Color PALE_BLUE = new Color(205, 235, 255);
    private static final Color PALE_PURPLE = new Color(235, 220, 255);

    private final Client client;
    private final CalcifiedRocksPlugin plugin;
    private final CalcifiedRocksConfig config;

    private boolean mouseOverClient;

    @Inject
    public CalcifiedRocksOverlay(
        Client client,
        CalcifiedRocksPlugin plugin,
        CalcifiedRocksConfig config)
    {
        this.client = client;
        this.plugin = plugin;
        this.config = config;

        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ALWAYS_ON_TOP);
        setPriority(PRIORITY_HIGHEST);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        Player player = client.getLocalPlayer();

        if (player == null)
        {
            return null;
        }

        WorldPoint location = player.getWorldLocation();

        if (location == null || location.getRegionID() != CAM_TORUM_REGION)
        {
            return null;
        }

        boolean hiddenByHover =
            config.hideOnHover() && mouseOverClient;

        boolean showMiningOverlay =
            config.miningOverlay() &&
            plugin.isActivelyMining() &&
            isNearCalcifiedRock(location) &&
            !hiddenByHover;

        boolean showWaterAlert =
            config.waterOverlay() &&
            plugin.isWaterEventActive() &&
            !hiddenByHover;

        if (!showMiningOverlay && !showWaterAlert)
        {
            return null;
        }

        int width = client.getCanvasWidth();
        int height = client.getCanvasHeight();

        if (width <= 0 || height <= 0)
        {
            return null;
        }

        Graphics2D g = (Graphics2D) graphics.create();

        try
        {
            g.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
            );

            if (showMiningOverlay)
            {
                int opacity = Math.max(
                    10,
                    Math.min(85, config.overlayOpacity())
                );

                g.setComposite(AlphaComposite.getInstance(
                    AlphaComposite.SRC_OVER,
                    opacity / 100.0f
                ));

                g.setColor(DARK_OVERLAY);
                g.fillRect(0, 0, width, height);

                g.setComposite(AlphaComposite.SrcOver);

                drawMiningCountdown(g, width, height, showWaterAlert);
            }
            else if (showWaterAlert)
            {
                drawWaterAlert(g, width, height);
            }
        }
        finally
        {
            g.dispose();
        }

        return new Dimension(width, height);
    }

    private boolean isNearCalcifiedRock(WorldPoint playerLocation)
    {
        int distance = Math.max(0, config.rockProximityTiles());

        for (CalcifiedRockTimer timer : plugin.getRockTimers())
        {
            if (timer.getLocation() != null &&
                playerLocation.distanceTo(timer.getLocation()) <= distance)
            {
                return true;
            }
        }

        return false;
    }

    private void drawMiningCountdown(
        Graphics2D g,
        int width,
        int height,
        boolean showWaterAlert)
    {
        int centerX = width / 2;
        int centerY = height / 2;

        g.setFont(new Font("Serif", Font.BOLD, 24));
        g.setColor(PINK);

        String title = "✦ CALCIFIED ROCKS ✦";
        int titleWidth = g.getFontMetrics().stringWidth(title);

        g.drawString(title, centerX - titleWidth / 2, centerY - 85);

        g.setFont(new Font("SansSerif", Font.BOLD, 48));
        g.setColor(PALE_PINK);

        String countdown = plugin.getRockSecondsRemaining() + "s";
        int countdownWidth = g.getFontMetrics().stringWidth(countdown);

        g.drawString(
            countdown,
            centerX - countdownWidth / 2,
            centerY - 29
        );

        g.setFont(new Font("SansSerif", Font.PLAIN, 15));
        g.setColor(PINK);

        String subtitle = "Mining countdown";
        int subtitleWidth = g.getFontMetrics().stringWidth(subtitle);

        g.drawString(
            subtitle,
            centerX - subtitleWidth / 2,
            centerY - 3
        );

        g.setFont(new Font("SansSerif", Font.BOLD, 20));
        g.setColor(PALE_PINK);

        String xpText = plugin.formatMiningXpPerHour();
        int xpWidth = g.getFontMetrics().stringWidth(xpText);

        g.drawString(
            xpText,
            centerX - xpWidth / 2,
            centerY + 35
        );

        g.setFont(new Font("SansSerif", Font.BOLD, 18));
        g.setColor(PALE_PURPLE);

        String shardText =
            plugin.formatBoneShardsPerHour() +
            "  •  " +
            plugin.getBoneShardsCollected() +
            " collected";

        int shardWidth = g.getFontMetrics().stringWidth(shardText);

        g.drawString(
            shardText,
            centerX - shardWidth / 2,
            centerY + 70
        );

        if (showWaterAlert)
        {
            drawWaterCountdown(g, centerX, centerY + 115);
        }
    }

    private void drawWaterCountdown(Graphics2D g, int centerX, int y)
    {
        g.setFont(new Font("SansSerif", Font.BOLD, 19));
        g.setColor(BLUE);

        String waterText =
            "✦ WATER EVENT  " +
            plugin.getWaterEventSecondsRemaining() +
            "s  ✦";

        int textWidth = g.getFontMetrics().stringWidth(waterText);

        g.drawString(
            waterText,
            centerX - textWidth / 2,
            y
        );
    }

    private void drawWaterAlert(Graphics2D g, int width, int height)
    {
        int centerX = width / 2;
        int centerY = height / 2;

        g.setFont(new Font("Serif", Font.BOLD, 25));
        g.setColor(BLUE);

        String title = "✦ WATER IS FLOWING ✦";
        int titleWidth = g.getFontMetrics().stringWidth(title);

        g.drawString(title, centerX - titleWidth / 2, centerY - 20);

        g.setFont(new Font("SansSerif", Font.BOLD, 30));
        g.setColor(PALE_BLUE);

        String countdown =
            plugin.getWaterEventSecondsRemaining() + "s";

        int countdownWidth = g.getFontMetrics().stringWidth(countdown);

        g.drawString(
            countdown,
            centerX - countdownWidth / 2,
            centerY + 22
        );

        g.setFont(new Font("SansSerif", Font.PLAIN, 15));

        String subtitle = "The calcified rocks are oozing water";
        int subtitleWidth = g.getFontMetrics().stringWidth(subtitle);

        g.drawString(
            subtitle,
            centerX - subtitleWidth / 2,
            centerY + 50
        );

        drawSparkles(g, centerX, centerY);
    }

    private void drawSparkles(Graphics2D g, int centerX, int centerY)
    {
        int[][] sparkles =
        {
            {-180, -35, 5},
            {-145, 28, 3},
            {-105, -55, 4},
            {105, -55, 4},
            {145, 28, 3},
            {180, -35, 5},
            {-75, 48, 3},
            {75, 48, 3}
        };

        for (int[] sparkle : sparkles)
        {
            int x = centerX + sparkle[0];
            int y = centerY + sparkle[1];
            int size = sparkle[2];

            g.setColor(BLUE);
            g.fillOval(x - size, y - size, size * 2, size * 2);

            g.setColor(PALE_BLUE);
            g.drawLine(x - size * 2, y, x + size * 2, y);
            g.drawLine(x, y - size * 2, x, y + size * 2);
        }
    }

    public void setMouseOverClient(boolean mouseOverClient)
    {
        this.mouseOverClient = mouseOverClient;
    }
}
