package com.kenzos.calcifiedrocksafktimer;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/**
 * Optional desktop companion window for the Calcified Rocks timer.
 * All Swing state is created and updated on the EDT. Game data is passed in
 * as simple values by the plugin; this class never calls the RuneLite client.
 */
public class CalcifiedRocksFloatingWindow
{
    private static final Color BACKGROUND = new Color(24, 20, 30);
    private static final Color PANEL = new Color(35, 29, 43);
    private static final Color PINK = new Color(245, 190, 220);
    private static final Color TEXT = new Color(238, 230, 242);
    private static final Color MUTED = new Color(177, 164, 188);
    private static final Color ALERT = new Color(170, 28, 43);

    private JFrame frame;
    private JPanel statusPanel;
    private JLabel statusLabel;
    private JLabel countdownLabel;
    private JLabel xpLabel;
    private JLabel shardsLabel;
    private Timer flashTimer;
    private boolean alertVisible;
    private boolean disposed;
    private boolean closedByUser;

    public CalcifiedRocksFloatingWindow()
    {
        SwingUtilities.invokeLater(this::createWindow);
    }

    private void createWindow()
    {
        if (disposed)
        {
            return;
        }

        frame = new JFrame("Calcified Rocks AFK Timer");
        frame.setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter()
        {
            @Override
            public void windowClosing(WindowEvent event)
            {
                closedByUser = true;
            }
        });
        frame.setAlwaysOnTop(true);
        frame.setMinimumSize(new Dimension(260, 190));
        frame.setSize(300, 220);
        frame.setLocationByPlatform(true);

        statusPanel = new JPanel(new BorderLayout(4, 8));
        statusPanel.setBackground(PANEL);
        statusPanel.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JLabel title = new JLabel("✦ CALCIFIED ROCKS ✦", SwingConstants.CENTER);
        title.setForeground(PINK);
        title.setFont(new Font("Serif", Font.BOLD, 18));

        statusLabel = new JLabel("Waiting for Calcified Rocks...", SwingConstants.CENTER);
        statusLabel.setForeground(MUTED);
        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 13));

        countdownLabel = new JLabel("--", SwingConstants.CENTER);
        countdownLabel.setForeground(TEXT);
        countdownLabel.setFont(new Font("SansSerif", Font.BOLD, 42));

        JPanel details = new JPanel(new GridLayout(2, 1, 2, 2));
        details.setOpaque(false);

        xpLabel = new JLabel("0 xp/hr", SwingConstants.CENTER);
        xpLabel.setForeground(PINK);
        xpLabel.setFont(new Font("SansSerif", Font.BOLD, 12));

        shardsLabel = new JLabel("0 shards/hr  •  0 collected", SwingConstants.CENTER);
        shardsLabel.setForeground(MUTED);
        shardsLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));

        details.add(xpLabel);
        details.add(shardsLabel);

        statusPanel.add(title, BorderLayout.NORTH);
        statusPanel.add(countdownLabel, BorderLayout.CENTER);
        statusPanel.add(statusLabel, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(4, 8));
        content.setBackground(BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        content.add(statusPanel, BorderLayout.CENTER);
        content.add(details, BorderLayout.SOUTH);

        frame.setContentPane(content);
        flashTimer = new Timer(450, event -> {
            alertVisible = !alertVisible;
            statusPanel.setBackground(alertVisible ? ALERT : PANEL);
            countdownLabel.setForeground(alertVisible ? Color.WHITE : TEXT);
        });
        flashTimer.setRepeats(true);

        frame.setVisible(true);
    }

    public boolean isClosedByUser()
    {
        return closedByUser;
    }

    public void updateStatus(
        boolean inMiningArea,
        boolean activelyMining,
        boolean hasCurrentRock,
        int secondsRemaining,
        String xpRate,
        String shardRate,
        int shardsCollected)
    {
        SwingUtilities.invokeLater(() -> {
            if (disposed || frame == null)
            {
                return;
            }

            xpLabel.setText(xpRate);
            shardsLabel.setText(shardRate + "  •  " + shardsCollected + " collected");

            if (!inMiningArea)
            {
                statusLabel.setText("Waiting for Cam Torum");
                countdownLabel.setText("--");
                countdownLabel.setForeground(TEXT);
                stopFlashing();
            }
            else if (!hasCurrentRock)
            {
                statusLabel.setText("Waiting for a rock");
                countdownLabel.setText("--");
                countdownLabel.setForeground(TEXT);
                stopFlashing();
            }
            else if (!activelyMining)
            {
                statusLabel.setText("Ready when you are");
                countdownLabel.setText("--");
                countdownLabel.setForeground(TEXT);
                stopFlashing();
            }
            else if (secondsRemaining <= 0)
            {
                statusLabel.setText("CLICK NEXT ROCK");
                countdownLabel.setText("NOW");
                startFlashing();
            }
            else
            {
                statusLabel.setText("Mining countdown");
                countdownLabel.setText(secondsRemaining + "s");
                countdownLabel.setForeground(TEXT);
                stopFlashing();
            }
        });
    }

    private void startFlashing()
    {
        if (flashTimer != null && !flashTimer.isRunning())
        {
            alertVisible = false;
            flashTimer.start();
        }
    }

    private void stopFlashing()
    {
        if (flashTimer != null)
        {
            flashTimer.stop();
        }

        alertVisible = false;

        if (statusPanel != null)
        {
            statusPanel.setBackground(PANEL);
        }

        if (countdownLabel != null)
        {
            countdownLabel.setForeground(TEXT);
        }
    }

    public void dispose()
    {
        SwingUtilities.invokeLater(() -> {
            disposed = true;
            stopFlashing();

            if (frame != null)
            {
                frame.dispose();
                frame = null;
            }
        });
    }
}
