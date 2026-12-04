package view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * The navy bar across the top of a screen: the app name on the left and a few actions on
 * the right, as in the team's Figma design.
 *
 * <p>It only arranges what it is given; the screen that uses it still owns the buttons and
 * what they do (SRP). Any screen can reuse it.</p>
 */
public class TopBar extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final int DOT_SIZE = 14;

    /**
     * Creates a top bar.
     *
     * @param title   the app name shown on the left
     * @param actions buttons or other controls shown on the right, left to right
     */
    public TopBar(String title, JComponent... actions) {
        super(new BorderLayout());
        setOpaque(true);
        setBackground(UiTheme.NAVY);
        setBorder(BorderFactory.createEmptyBorder(14, 28, 14, 28));

        final JLabel brand = UiTheme.label(title, Font.BOLD, 20, Color.WHITE);
        brand.setIcon(new Dot());
        brand.setIconTextGap(10);
        add(brand, BorderLayout.WEST);

        final JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        for (JComponent action : actions) {
            right.add(action);
        }
        add(right, BorderLayout.EAST);
    }

    /** The small green dot in front of the app name. */
    private static final class Dot implements Icon {

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            final Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(UiTheme.GREEN);
            g.fillOval(x, y, DOT_SIZE, DOT_SIZE);
            g.setColor(UiTheme.NAVY);
            g.fillOval(x + 4, y + 4, DOT_SIZE - 8, DOT_SIZE - 8);
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return DOT_SIZE;
        }

        @Override
        public int getIconHeight() {
            return DOT_SIZE;
        }
    }
}
