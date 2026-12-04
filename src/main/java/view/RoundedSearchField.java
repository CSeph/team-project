package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

import javax.swing.BorderFactory;
import javax.swing.JTextField;

/**
 * A pill-shaped text field with a magnifier icon and a grey hint text, as in the Figma
 * search bar.
 *
 * <p>It is still an ordinary {@link JTextField}, so everything that already uses the search
 * field (listeners, tests that look it up by name) keeps working. Only the drawing changes:
 * {@link #paintComponent} paints the pill and icon first, then lets the normal text field draw
 * the text on top (Template Method: Swing decides the order, we fill in one step).</p>
 */
public class RoundedSearchField extends JTextField {

    private static final long serialVersionUID = 1L;

    private static final Color OUTLINE = new Color(220, 226, 236);
    private static final int ICON_LEFT = 16;
    private static final int TEXT_LEFT = 42;

    private final String hint;

    /**
     * Creates the search field.
     *
     * @param columns how wide the field wants to be, in characters
     * @param hint    grey text shown while the field is empty and not focused
     */
    public RoundedSearchField(int columns, String hint) {
        super(columns);
        this.hint = hint;
        setOpaque(false);
        setFont(UiTheme.font(Font.PLAIN, 15));
        setForeground(UiTheme.TEXT);
        setBorder(BorderFactory.createEmptyBorder(10, TEXT_LEFT, 10, 18));
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                repaint();
            }

            @Override
            public void focusLost(FocusEvent event) {
                repaint();
            }
        });
    }

    /**
     * Returns the grey hint text.
     *
     * @return the hint shown while the field is empty
     */
    public String getHint() {
        return hint;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        final Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        final int width = getWidth() - 1;
        final int height = getHeight() - 1;
        g.setColor(UiTheme.ROW);
        g.fillRoundRect(0, 0, width, height, height, height);
        g.setColor(isFocusOwner() ? UiTheme.BLUE : OUTLINE);
        g.drawRoundRect(0, 0, width, height, height, height);

        final int middle = getHeight() / 2;
        g.setColor(UiTheme.MUTED);
        g.setStroke(new BasicStroke(2f));
        g.drawOval(ICON_LEFT, middle - 8, 12, 12);
        g.drawLine(ICON_LEFT + 10, middle + 2, ICON_LEFT + 15, middle + 7);
        g.dispose();

        super.paintComponent(graphics);

        if (getText().isEmpty() && !isFocusOwner()) {
            final Graphics2D text = (Graphics2D) graphics.create();
            text.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            text.setColor(UiTheme.MUTED);
            text.setFont(getFont());
            final FontMetrics metrics = text.getFontMetrics();
            final int baseline = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
            text.drawString(hint, getInsets().left, baseline);
            text.dispose();
        }
    }
}
