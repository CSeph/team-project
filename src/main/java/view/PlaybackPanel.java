package view;

import interface_adapter.analyze.PlaybackFrame;
import interface_adapter.analyze.PlaybackTimeline;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Plays the subtitle timeline like a video player (no picture), applying the user's settings.
 * All decisions come from {@link PlaybackTimeline}; this class only draws and keeps time.
 */
public class PlaybackPanel extends JPanel {

    private static final int TICK_MILLIS = 100;
    private static final Color SCREEN = new Color(18, 18, 24);
    private static final Color WARN_COLOR = new Color(255, 196, 61);
    private static final Color SKIP_COLOR = new Color(220, 70, 70);
    private static final Color MUTE_COLOR = new Color(140, 140, 155);
    private static final Color PROGRESS = new Color(78, 123, 198);

    private final JLabel bannerLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel captionLabel = new JLabel(" ", SwingConstants.CENTER);
    private final JLabel timeLabel = UiTheme.label("00:00:00 / 00:00:00", Font.PLAIN, 13, UiTheme.TEXT);
    private final JButton playButton = new JButton("Play");
    private final JComboBox<String> speedBox = new JComboBox<>(new String[] {"1x", "5x", "10x"});
    private final SeekBar seekBar = new SeekBar();
    private final Timer timer = new Timer(TICK_MILLIS, event -> tick());

    private PlaybackTimeline timeline = PlaybackTimeline.empty();
    private long positionMillis;

    public PlaybackPanel() {
        setLayout(new BorderLayout(0, 10));
        setOpaque(false);

        JPanel screen = new JPanel(new BorderLayout());
        screen.setBackground(SCREEN);
        screen.setPreferredSize(new Dimension(400, 200));
        screen.setBorder(BorderFactory.createEmptyBorder(14, 20, 20, 20));
        bannerLabel.setFont(UiTheme.font(Font.BOLD, 15));
        bannerLabel.setForeground(WARN_COLOR);
        captionLabel.setFont(UiTheme.font(Font.BOLD, 22));
        captionLabel.setForeground(Color.WHITE);
        screen.add(bannerLabel, BorderLayout.NORTH);
        screen.add(captionLabel, BorderLayout.CENTER);

        UiTheme.flatButton(playButton, Color.WHITE, PROGRESS);
        playButton.addActionListener(event -> togglePlay());
        speedBox.setFocusable(false);

        JPanel controls = new JPanel(new BorderLayout(10, 0));
        controls.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(playButton);
        left.add(speedBox);
        left.add(timeLabel);
        controls.add(seekBar, BorderLayout.NORTH);
        controls.add(left, BorderLayout.SOUTH);

        add(screen, BorderLayout.CENTER);
        add(controls, BorderLayout.SOUTH);
        render();
    }

    /** Swaps in an updated timeline (for example after a reject) without rewinding. */
    public void updateTimeline(PlaybackTimeline timeline) {
        this.timeline = timeline;
        positionMillis = Math.min(positionMillis, timeline.getDurationMillis());
        render();
    }

    /** Loads a new timeline and rewinds to the start. */
    public void setTimeline(PlaybackTimeline timeline) {
        timer.stop();
        playButton.setText("Play");
        this.timeline = timeline;
        positionMillis = 0;
        render();
    }

    private void togglePlay() {
        if (timeline.getDurationMillis() == 0) {
            return;
        }
        if (timer.isRunning()) {
            timer.stop();
            playButton.setText("Play");
        } else {
            if (positionMillis >= timeline.getDurationMillis()) {
                positionMillis = 0;
            }
            timer.start();
            playButton.setText("Pause");
        }
    }

    private void tick() {
        int speed = Integer.parseInt(((String) speedBox.getSelectedItem()).replace("x", ""));
        positionMillis += (long) TICK_MILLIS * speed;
        if (positionMillis >= timeline.getDurationMillis()) {
            positionMillis = timeline.getDurationMillis();
            timer.stop();
            playButton.setText("Play");
        }
        render();
    }

    private void seekTo(long millis) {
        positionMillis = Math.max(0, Math.min(millis, timeline.getDurationMillis()));
        render();
    }

    private void render() {
        PlaybackFrame frame = timeline.frameAt(positionMillis);
        if (frame.getSkipToMillis() != PlaybackFrame.NO_SKIP) {
            positionMillis = frame.getSkipToMillis();
        }
        bannerLabel.setText(frame.getBanner().isEmpty() ? " " : frame.getBanner());
        captionLabel.setText(frame.getCaptionText().isEmpty() ? " " : "<html><center>"
                + escape(frame.getCaptionText()) + "</center></html>");
        timeLabel.setText(format(positionMillis) + " / " + format(timeline.getDurationMillis()));
        seekBar.repaint();
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String format(long millis) {
        long s = millis / 1000;
        return String.format("%02d:%02d:%02d", s / 3600, (s % 3600) / 60, s % 60);
    }

    /** A YouTube-style progress bar with a marker at each trigger; click or drag to seek. */
    private final class SeekBar extends JComponent {

        SeekBar() {
            setPreferredSize(new Dimension(400, 22));
            MouseAdapter mouse = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    seekTo(millisAt(e.getX()));
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    seekTo(millisAt(e.getX()));
                }
            };
            addMouseListener(mouse);
            addMouseMotionListener(mouse);
        }

        private long millisAt(int x) {
            double fraction = Math.max(0, Math.min(1, x / (double) getWidth()));
            return (long) (fraction * timeline.getDurationMillis());
        }

        private int xAt(long millis) {
            long duration = Math.max(1, timeline.getDurationMillis());
            return (int) (millis * (getWidth() - 1) / duration);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int mid = getHeight() / 2;

            g.setColor(new Color(220, 224, 232));
            g.fillRoundRect(0, mid - 3, getWidth(), 6, 6, 6);
            g.setColor(PROGRESS);
            g.fillRoundRect(0, mid - 3, xAt(positionMillis), 6, 6, 6);

            g.setStroke(new BasicStroke(3));
            for (PlaybackTimeline.Item item : timeline.getTriggerItems()) {
                g.setColor(colorFor(item.getAction()));
                int x = xAt(item.getStart());
                g.drawLine(x, mid - 8, x, mid + 8);
            }

            g.setColor(PROGRESS);
            g.fillOval(xAt(positionMillis) - 6, mid - 6, 12, 12);
            g.dispose();
        }

        private Color colorFor(PlaybackTimeline.Action action) {
            if (action == PlaybackTimeline.Action.SKIP) {
                return SKIP_COLOR;
            }
            if (action == PlaybackTimeline.Action.MUTE) {
                return MUTE_COLOR;
            }
            return WARN_COLOR;
        }
    }
}
