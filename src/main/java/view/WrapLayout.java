package view;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Insets;

/** Flow layout that keeps controls on one line until the available width requires wrapping. */
final class WrapLayout extends FlowLayout {
  WrapLayout(int alignment, int horizontalGap, int verticalGap) {
    super(alignment, horizontalGap, verticalGap);
  }

  @Override
  public Dimension preferredLayoutSize(Container target) {
    return layoutSize(target, true);
  }

  @Override
  public Dimension minimumLayoutSize(Container target) {
    return layoutSize(target, false);
  }

  private Dimension layoutSize(Container target, boolean preferred) {
    synchronized (target.getTreeLock()) {
      final Insets insets = target.getInsets();
      final int availableWidth =
          target.getWidth() > 0
              ? target.getWidth() - insets.left - insets.right
              : Integer.MAX_VALUE;
      int width = 0;
      int height = 0;
      int rowWidth = 0;
      int rowHeight = 0;
      for (Component component : target.getComponents()) {
        if (!component.isVisible()) {
          continue;
        }
        final Dimension size =
            preferred ? component.getPreferredSize() : component.getMinimumSize();
        final int nextWidth = rowWidth == 0 ? size.width : rowWidth + getHgap() + size.width;
        if (rowWidth > 0 && nextWidth > availableWidth) {
          width = Math.max(width, rowWidth);
          height += rowHeight + getVgap();
          rowWidth = 0;
          rowHeight = 0;
        }
        rowWidth = rowWidth == 0 ? size.width : rowWidth + getHgap() + size.width;
        rowHeight = Math.max(rowHeight, size.height);
      }
      width = Math.max(width, rowWidth);
      height += rowHeight;
      return new Dimension(
          width + insets.left + insets.right + getHgap() * 2,
          height + insets.top + insets.bottom + getVgap() * 2);
    }
  }

  @Override
  public void layoutContainer(Container target) {
    synchronized (target.getTreeLock()) {
      final Insets insets = target.getInsets();
      final int left = insets.left + getHgap();
      final int right = target.getWidth() - insets.right - getHgap();
      int x = left;
      int y = insets.top + getVgap();
      int rowHeight = 0;
      for (Component component : target.getComponents()) {
        if (!component.isVisible()) {
          continue;
        }
        final Dimension size = component.getPreferredSize();
        if (x > left && x + size.width > right) {
          x = left;
          y += rowHeight + getVgap();
          rowHeight = 0;
        }
        component.setBounds(x, y, size.width, size.height);
        x += size.width + getHgap();
        rowHeight = Math.max(rowHeight, size.height);
      }
    }
  }
}
