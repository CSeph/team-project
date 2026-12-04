package view;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * Colour, fonts and small building blocks shared by the app's screen, taken from the
 * team's Figma design
 */
public final class UiTheme {
    /** Light gery page background behind the cards. */
    public static final Color PAGE = new Color(244, 246, 250);
    /** White card background. */
    public static final Color CARD = Color.WHITE;
    /** Pale background for a row inside a card. */
    public static final Color ROW = new Color(241, 244, 249);
    /** Dark navy used for the profile hero. */
    public static final Color NAVY = new Color(22, 33, 58);
    /** Slightly lighter navy for a box placed on the hero. */
    public static final Color NAVY_LIGHT = new Color(36, 50, 77);
    /** Main text colour. */
    public static final Color TEXT = new Color(17, 24, 39);
    /** Secondary text colour. */
    public static final Color MUTED = new Color(107, 114, 128);
    /** Secondary text colour on the navy hero. */
    public static final Color MUTED_ON_NAVY = new Color(169, 180, 200);
    /** Main blue accent. */
    public static final Color BLUE = new Color(59, 111, 224);
    /** Blue text on a pale blue pill. */
    public static final Color BLUE_TEXT = new Color(53, 88, 200);
    /** Pale blue pill background. */
    public static final Color BLUE_SOFT = new Color(232, 238, 253);
    /** Green accent. */
    public static final Color GREEN = new Color(30, 158, 122);
    /** Pale green background. */
    public static final Color GREEN_SOFT = new Color(227, 246, 239);
    /** Error text colour. */
    public static final Color ERROR = new Color(177, 28, 28);

    /** Corner radius of cards. (simply cause oval looks elegant) */
    public static final int RADIUS = 18;
    /** Standard padding inside a card. */
    public static final int PAD = 16;

    private static final String FAMILY = Font.SANS_SERIF;

    private UiTheme() {
    }

    /**
     * Returns the app font at a given style and size.
     *
     * @param style {@link Font#PLAIN} or {@link Font#BOLD}
     * @param size  point size
     * @return the font
     */
    public static Font font(int style, float size) {
        return new Font(FAMILY, style, Math.round(size));
    }

    /**
     * Creates a label with the given text, font and colour.
     *
     * @param text  label text
     * @param style font style
     * @param size  font size
     * @param color text colour
     * @return the label
     */
    public static JLabel label(String text, int style, float size, Color color){
        final JLabel label = new JLabel(text);
        label.setFont(font(style, size));
        label.setForeground(color);
        return label;
    }
    /**
     * Styles a button as a flat rounded button.
     *
     * @param button     the button to style
     * @param foreground text colour
     * @param background fill colour
     * @return the same button, for chaining
     */
    public static JButton flatButton(JButton button, Color foreground, Color background) {
        button.setFont(font(Font.BOLD, 13));
        button.setForeground(foreground);
        button.setBackground(background);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setContentAreaFilled(true);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        return button;
    }
    /**
     * Creates a label drawn on a rounded rectangle.
     *
     * @param text       label text
     * @param foreground text colour
     * @param background fill colour
     * @param arc        corner arc in pixels; 0 or less makes fully round ends
     * @return the label
     */
    public static JLabel roundedLabel(String text, Color foreground, Color background, int arc) {
        final JLabel label = new JLabel(text, SwingConstants.CENTER) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                final Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(background);
                final int corner = arc > 0 ? arc : getHeight();
                g.fillRoundRect(0, 0, getWidth(), getHeight(), corner, corner);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        label.setForeground(foreground);
        return label;
    }

    /**
     * Creates a small rounded "pill" label, e.g. for an action like "Skip content".
     *
     * @param text       pill text
     * @param foreground text colour
     * @param background fill colour
     * @return the pill
     */
    public static JLabel pill(String text, Color foreground, Color background) {
        final JLabel pill = roundedLabel(text, foreground, background, 0);
        pill.setFont(font(Font.BOLD, 12));
        pill.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
        return pill;
    }

    /**
     * A panel painted as a rounded rectangle. Children are laid out by the given layout.
     */
    public static class RoundedPanel extends JPanel {

        private static final long serialVersionUID = 1L;

        private final Color fill;
        private final int radius;

        /**
         * Creates a rounded panel.
         *
         * @param layout  layout for the children
         * @param fill    background colour
         * @param radius  corner radius in pixels
         * @param padding empty space between the edge and the children
         */
        public RoundedPanel(LayoutManager layout, Color fill, int radius, int padding) {
            super(layout);
            this.fill = fill;
            this.radius = radius;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /**
     * Creates a white card with the standard radius and padding.
     *
     * @param layout layout for the card's children
     * @return the card
     */
    public static RoundedPanel card(LayoutManager layout) {
        return new RoundedPanel(layout, CARD, RADIUS, PAD);
    }

    /**
     * A filled circle with centred text, used for the profile avatar.
     */
    public static class Avatar extends JLabel {

        private static final long serialVersionUID = 1L;

        private transient BufferedImage image;

        /**
         * Creates an avatar.
         *
         * @param diameter size of the circle in pixels
         */
        public Avatar(int diameter) {
            super("", SwingConstants.CENTER);
            setPreferredSize(new Dimension(diameter, diameter));
            setMinimumSize(getPreferredSize());
            setMaximumSize(getPreferredSize());
            setFont(font(Font.BOLD, diameter * 0.36f));
            setForeground(Color.WHITE);
        }

        /**
         * Shows a photo inside the circle instead of the initials.
         *
         * @param image the photo, or null to go back to the initials
         */
        public void setImage(BufferedImage image) {
            this.image = image;
            repaint();
        }

        /**
         * Tells whether a photo is shown.
         *
         * @return true when a photo is shown instead of the initials
         */
        public boolean hasImage() {
            return image != null;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            final int size = Math.min(getWidth(), getHeight());
            final int left = (getWidth() - size) / 2;
            final int top = (getHeight() - size) / 2;
            if (image == null) {
                g.setColor(BLUE);
                g.fillOval(left, top, size, size);
                g.dispose();
                super.paintComponent(graphics);
                return;
            }
            // Fill the circle like "cover": scale until both sides fit, then crop to the circle.
            g.setClip(new Ellipse2D.Float(left, top, size, size));
            final double scale = Math.max((double) size / image.getWidth(),
                    (double) size / image.getHeight());
            final int width = (int) Math.round(image.getWidth() * scale);
            final int height = (int) Math.round(image.getHeight() * scale);
            g.drawImage(image, left + (size - width) / 2, top + (size - height) / 2, width, height, null);
            g.dispose();
        }
    }
}
