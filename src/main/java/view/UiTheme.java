package view;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;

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
}
