package assignment;

import game2D.Animation;
import game2D.Sprite;
import game2D.TileMap;

import java.awt.*;

/**
 * Projectile - a small circular shot fired by the AstronautEnemy.
 * Travels in a straight line and deactivates on tile or player collision.
 *
 * @author Assignment
 */
public class Projectile extends Sprite {

    /** Radius of the circular projectile in pixels. */
    private static final int RADIUS = 6;

    /** Colour of the projectile. */
    private Color colour;

    /**
     * Constructs a projectile at the given world position moving toward a target.
     *
     * @param startX   World x of the origin (enemy centre).
     * @param startY   World y of the origin.
     * @param targetX  World x of the target (player centre).
     * @param targetY  World y of the target.
     * @param speed    Speed in px/ms.
     */
    public Projectile(float startX, float startY, float targetX, float targetY, float speed) {
        super(new Animation()); // no image – drawn as a shape
        x = startX;
        y = startY;
        width  = RADIUS * 2;
        height = RADIUS * 2;
        colour = new Color(255, 120, 0);

        // Normalise direction vector
        float dxRaw = targetX - startX;
        float dyRaw = targetY - startY;
        float len = (float)Math.sqrt(dxRaw * dxRaw + dyRaw * dyRaw);
        if (len > 0) {
            dx = (dxRaw / len) * speed;
            dy = (dyRaw / len) * speed;
        }
    }

    /**
     * Updates the projectile's position and checks for tile collisions.
     *
     * @param elapsed Time in ms.
     * @param map     Tile map for solid-tile testing.
     */
    public void update(long elapsed, TileMap map) {
        if (!active) return;
        x += dx * elapsed;
        y += dy * elapsed;

        // Deactivate if hitting a solid tile
        if (map.isSolid(x + RADIUS, y + RADIUS)) {
            active = false;
        }

        // Out-of-bounds check
        if (x < 0 || x > map.getPixelWidth() || y < 0 || y > map.getPixelHeight()) {
            active = false;
        }
    }

    /**
     * Draws the projectile as an orange circle with a glow.
     *
     * @param g       Graphics context.
     * @param xOffset Camera x offset.
     * @param yOffset Camera y offset.
     */
    @Override
    public void draw(Graphics2D g, int xOffset, int yOffset) {
        if (!active) return;
        int sx = (int)(x - xOffset);
        int sy = (int)(y - yOffset);

        // Glow
        g.setColor(new Color(255, 200, 0, 80));
        g.fillOval(sx - RADIUS, sy - RADIUS, RADIUS * 4, RADIUS * 4);

        // Core
        g.setColor(colour);
        g.fillOval(sx, sy, RADIUS * 2, RADIUS * 2);
    }
}
