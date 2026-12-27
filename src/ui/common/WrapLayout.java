package ui.common;

import java.awt.*;

/**
 * FlowLayout that wraps to a second row and reports the correct height, so toolbar
 * buttons are never hidden when the window is small.
 * Owner: FE Dev 1.
 */
public class WrapLayout extends FlowLayout {

    private static final long serialVersionUID = 1L;

    public WrapLayout(int align, int hgap, int vgap) { super(align, hgap, vgap); }

    @Override
    public Dimension preferredLayoutSize(Container target) {
        synchronized (target.getTreeLock()) {
            Insets in = target.getInsets();
            int max = target.getWidth() == 0 ? Integer.MAX_VALUE
                    : target.getWidth() - in.left - in.right - getHgap() * 2;
            int width = 0, height = 0, rowWidth = 0, rowHeight = 0;
            for (Component c : target.getComponents()) {
                if (!c.isVisible()) continue;
                Dimension d = c.getPreferredSize();
                if (rowWidth > 0 && rowWidth + getHgap() + d.width > max) {
                    width = Math.max(width, rowWidth);
                    height += rowHeight + getVgap();
                    rowWidth = 0;
                    rowHeight = 0;
                }
                rowWidth += (rowWidth > 0 ? getHgap() : 0) + d.width;
                rowHeight = Math.max(rowHeight, d.height);
            }
            width = Math.max(width, rowWidth);
            height += rowHeight;
            return new Dimension(width + in.left + in.right + getHgap() * 2,
                    height + in.top + in.bottom + getVgap() * 2);
        }
    }

    @Override
    public Dimension minimumLayoutSize(Container target) {
        Dimension d = preferredLayoutSize(target);
        return new Dimension(0, d.height);
    }
}
