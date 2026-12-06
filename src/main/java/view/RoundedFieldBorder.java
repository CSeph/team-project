package view;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import javax.swing.JTextField;
import javax.swing.border.AbstractBorder;

/**
 * A rounded border for text and password fields: a grey outline with a faint inner shadow along the
 * top (so the box looks pressed into the page), which turns blue while the field has keyboard
 * focus.
 *
 * <p>Fields using it are made non-opaque so the square corners outside the rounded outline show the
 * white card behind them.
 */
public class RoundedFieldBorder extends AbstractBorder {

  private static final long serialVersionUID = 1L;

  private static final Color OUTLINE = new Color(203, 210, 222);
  private static final Color INNER_SHADOW = new Color(0, 0, 0, 18);
  private static final int ARC = 12;
  private static final int PAD_X = 12;
  private static final int PAD_Y = 9;

  /**
   * Gives a field the rounded look and repaints it when focus moves, so the outline changes colour.
   *
   * @param field the text or password field to style
   * @param <T> the field type, returned unchanged so the call can sit inside {@code add(...)}
   * @return the same field
   */
  public static <T extends JTextField> T apply(T field) {
    field.setBorder(new RoundedFieldBorder());
    field.setOpaque(false);
    field.setFont(UiTheme.font(Font.PLAIN, 14));
    field.setForeground(UiTheme.TEXT);
    field.setCaretColor(UiTheme.BLUE);
    field.addFocusListener(
        new FocusAdapter() {
          @Override
          public void focusGained(FocusEvent event) {
            field.repaint();
          }

          @Override
          public void focusLost(FocusEvent event) {
            field.repaint();
          }
        });
    return field;
  }

  @Override
  public void paintBorder(
      Component component, Graphics graphics, int x, int y, int width, int height) {
    final Graphics2D g = (Graphics2D) graphics.create();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

    // The border is painted after the text, so it only touches the padding: a faint shadow along
    // the inside top edge, then the outline.
    g.setColor(INNER_SHADOW);
    g.fillRoundRect(x + 2, y + 2, width - 5, 4, ARC / 2, ARC / 2);

    final boolean focused = component.hasFocus();
    g.setStroke(new BasicStroke(focused ? 2f : 1f));
    g.setColor(focused ? UiTheme.BLUE : OUTLINE);
    g.drawRoundRect(x + 1, y + 1, width - 3, height - 3, ARC, ARC);
    g.dispose();
  }

  @Override
  public Insets getBorderInsets(Component component) {
    return new Insets(PAD_Y, PAD_X, PAD_Y, PAD_X);
  }

  @Override
  public Insets getBorderInsets(Component component, Insets insets) {
    insets.set(PAD_Y, PAD_X, PAD_Y, PAD_X);
    return insets;
  }
}
