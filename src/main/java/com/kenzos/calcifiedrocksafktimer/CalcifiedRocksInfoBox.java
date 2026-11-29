
package com.kenzos.calcifiedrocksafktimer;

import java.awt.Color;
import java.awt.image.BufferedImage;

import net.runelite.client.plugins.Plugin;
import net.runelite.client.ui.overlay.infobox.InfoBox;

public class CalcifiedRocksInfoBox extends InfoBox
{
    private String text;
    private Color textColor;

    public CalcifiedRocksInfoBox(
        BufferedImage image,
        Plugin plugin,
        String text,
        Color textColor)
    {
        super(image, plugin);
        this.text = text;
        this.textColor = textColor;
    }

    public void setText(String text)
    {
        this.text = text;
    }

    public void setTextColor(Color textColor)
    {
        this.textColor = textColor;
    }

    @Override
    public String getText()
    {
        return text;
    }

    @Override
    public Color getTextColor()
    {
        return textColor;
    }
}
