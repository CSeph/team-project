package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import javax.swing.JButton;

/**
 * A round blue badge with a pen drawn on it, used as an "edit" button (for example on top of a
 * profile picture).
 *
 * <p>The pen is drawn with {@link Graphics2D} instead of a text character such as "✎", because many
 * fonts (including Windows' defaults) have no glyph for it and show an empty box instead.
 */
public class PenButton extends JButton {

  private static final long serialVersionUID = 1L;

  private static final Color SHADOW = new Color(0, 0, 0, 45);

  /**
   * Creates the badge.
   *
   * @param size diameter in pixels
   * @param toolTipText what the button does, shown on hover and read by screen readers
   */
  public PenButton(int size, String toolTipText) {
    setPreferredSize(new Dimension(size, size));
    setSize(size, size);
    setToolTipText(toolTipText);
    getAccessibleContext().setAccessibleName(toolTipText);
    setContentAreaFilled(false);
    setBorderPainted(false);
    setFocusPainted(false);
    setOpaque(false);
    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
  }

  @Override
  protected void paintComponent(Graphics graphics) {
    final Graphics2D g = (Graphics2D) graphics.create();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    final int diameter = Math.min(getWidth(), getHeight()) - 3;

    // Soft shadow below the badge, then the badge with a white ring.
    g.setColor(SHADOW);
    g.fillOval(1, 3, diameter, diameter);
    g.setColor(Color.WHITE);
    g.fillOval(0, 0, diameter, diameter);
    g.setColor(getModel().isRollover() ? UiTheme.BLUE_TEXT : UiTheme.BLUE);
    g.fillOval(2, 2, diameter - 4, diameter - 4);

    // The pen: a body and a tip, drawn upright around the centre and then turned 45 degrees.
    g.translate(diameter / 2.0, diameter / 2.0);
    g.rotate(Math.toRadians(45));
    final int length = diameter / 2;
    final int width = Math.max(4, diameter / 7);
    g.setColor(Color.WHITE);
    g.fillRoundRect(-width / 2, -length / 2, width, length - width, 2, 2);
    final Polygon tip =
        new Polygon(
            new int[] {-width / 2, width / 2, 0},
            new int[] {length / 2 - width, length / 2 - width, length / 2},
            3);
    g.fillPolygon(tip);
    g.setColor(UiTheme.BLUE);
    g.setStroke(new BasicStroke(1.2f));
    g.drawLine(-width / 2, -length / 2 + width, width / 2, -length / 2 + width);
    g.dispose();
  }
}
