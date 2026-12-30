package net.titan.api;

/**
 * An SDK target for a preview or a user-initiated pointer assist. Pass an {@link NPC},
 * {@link Player}, {@link TileObject}, {@link GroundItem}, backpack {@link InventoryItem},
 * visible {@link Widget}, {@link WorldPoint}, {@link ScreenPoint} or a
 * {@link #rectangle(int, int, int, int) rectangle}. Custom implementations are unsupported.
 * The client copies the values when requested. Previews remain display-only.
 * A separate assist offer requires the user to initiate each move.
 */
public interface MousePreviewTarget {
    /** A rectangle in game canvas pixels, measured from the top left. Both dimensions must be positive. */
    static Rectangle rectangle(int x, int y, int width, int height) {
        return new Rectangle(x, y, width, height);
    }

    /** An immutable canvas rectangle. */
    final class Rectangle implements MousePreviewTarget {
        private final int x, y, width, height;

        private Rectangle(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        public int x() { return x; }
        public int y() { return y; }
        public int width() { return width; }
        public int height() { return height; }
    }
}
