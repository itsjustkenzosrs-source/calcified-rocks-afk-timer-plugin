package com.kenzos.calcifiedrocksafktimer;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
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
    private volatile boolean disposed;
    private volatile boolean closedByUser;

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
        frame.setUndecorated(true);
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.setAlwaysOnTop(true);
        frame.setMinimumSize(new Dimension(260, 190));
        frame.setSize(300, 220);
        frame.setLocationByPlatform(true);

        statusPanel = new JPanel(new BorderLayout(4, 8));
        statusPanel.setBackground(PANEL);
        statusPanel.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JLabel title = new JLabel("✦ CALCIFIED ROCKS ✦");
        title.setForeground(PINK);
        title.setFont(new Font("Serif", Font.BOLD, 15));

        JButton closeButton = new JButton("×");
        closeButton.setForeground(MUTED);
        closeButton.setBackground(PANEL);
        closeButton.setFont(new Font("SansSerif", Font.BOLD, 20));
        closeButton.setPreferredSize(new Dimension(32, 28));
        closeButton.setMinimumSize(new Dimension(32, 28));
        closeButton.setBorderPainted(false);
        closeButton.setFocusPainted(false);
        closeButton.setContentAreaFilled(true);
        closeButton.setOpaque(true);
        closeButton.setToolTipText("Close timer");
        closeButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeButton.addActionListener(event -> {
            closedByUser = true;
            frame.setVisible(false);
        });

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PANEL);
        header.setBorder(BorderFactory.createEmptyBorder(2, 4, 2, 2));
        header.add(title, BorderLayout.CENTER);
        header.add(closeButton, BorderLayout.EAST);

        Point[] dragOffset = new Point[1];
        MouseAdapter dragHandler = new MouseAdapter()
        {
            @Override
            public void mousePressed(MouseEvent event)
            {
                dragOffset[0] = event.getPoint();
            }

            @Override
            public void mouseDragged(MouseEvent event)
            {
                if (dragOffset[0] != null)
                {
                    Point location = frame.getLocation();
                    frame.setLocation(
                        location.x + event.getX() - dragOffset[0].x,
                        location.y + event.getY() - dragOffset[0].y
                    );
                }
            }
        };
        header.addMouseListener(dragHandler);
        header.addMouseMotionListener(dragHandler);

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

        statusPanel.add(header, BorderLayout.NORTH);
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

    public void setVisible(boolean visible)
    {
        SwingUtilities.invokeLater(() -> {
            if (!disposed && frame != null && !closedByUser)
            {
                frame.setVisible(visible);
            }
        });
    }

    public void updateStatus(
        boolean inMiningArea,
        boolean timerStarted,
        boolean hasCurrentRock,
        boolean alertActive,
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
            else if (alertActive)
            {
                statusLabel.setText("GET READY — CLICK NEXT ROCK");
                countdownLabel.setText(secondsRemaining <= 0 ? "NOW" : "1s");
                startFlashing();
            }
            else if (!hasCurrentRock)
            {
                statusLabel.setText("Waiting for a rock");
                countdownLabel.setText("--");
                countdownLabel.setForeground(TEXT);
                stopFlashing();
            }
            else if (!timerStarted)
            {
                statusLabel.setText("Ready when you are");
                countdownLabel.setText("--");
                countdownLabel.setForeground(TEXT);
                stopFlashing();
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
