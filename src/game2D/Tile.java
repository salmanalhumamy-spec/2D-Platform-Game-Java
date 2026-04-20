package game2D;

import java.awt.Image;

/**
 * Tile - represents a single cell in a tile map.
 * Each tile has an image and a flag indicating whether it blocks movement.
 *
 * @author Assignment
 */
public class Tile {

    /** The image rendered for this tile. */
    private Image image;

    /** Whether this tile is a solid obstacle for sprites. */
    private boolean solid;

    /**
     * Constructs a Tile.
     *
     * @param image The tile's image.
     * @param solid Whether the tile blocks sprite movement.
     */
    public Tile(Image image, boolean solid) {
        this.image = image;
        this.solid  = solid;
    }

    /** @return the tile image */
    public Image getImage() { return image; }

    /** @return true if this tile is solid (blocks movement) */
    public boolean isSolid() { return solid; }
}
