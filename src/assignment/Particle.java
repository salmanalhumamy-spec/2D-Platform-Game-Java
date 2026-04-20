package assignment;

import java.awt.*;

/**
 * Particle - a single star/spark particle spawned when an enemy dies.
 * Flies outward from the death point, rotating and fading over time.
 *
 * @author Assignment
 */
public class Particle {

    /** World position. */
    private float x, y;
    /** Velocity in px/ms. */
    private float dx, dy;
    /** Remaining lifetime in ms. */
    private long life;
    /** Total lifetime for fade calculation. */
    private final long totalLife;
    /** Rotation angle in radians. */
    private float angle;
    /** Rotation speed in radians/ms. */
    private float spin;
    /** Particle colour. */
    private Color colour;

    /**
     * Constructs a Particle at the given world position with random velocity.
     *
     * @param x      World x origin.
     * @param y      World y origin.
     * @param colour Particle colour.
     */
    public Particle(float x, float y, Color colour) {
        this.x      = x;
        this.y      = y;
        this.colour = colour;
        totalLife   = 600 + (long)(Math.random() * 400);
        life        = totalLife;

        // Random outward velocity
        double angle = Math.random() * Math.PI * 2;
        float  speed = 0.1f + (float)(Math.random() * 0.3f);
        dx   = (float)(Math.cos(angle) * speed);
        dy   = (float)(Math.sin(angle) * speed) - 0.2f; // slight upward bias
        this.angle = (float)(Math.random() * Math.PI * 2);
        spin = (float)(Math.random() * 0.01f - 0.005f);
    }

    /**
     * Updates the particle physics and countdown.
     *
     * @param elapsed Time in ms.
     */
    public void update(long elapsed) {
        x     += dx * elapsed;
        y     += dy * elapsed;
        dy    += 0.0005f * elapsed; // gravity
        angle += spin * elapsed;
        life  -= elapsed;
    }

    /**
     * Draws the particle as a small rotated star, fading out as it dies.
     *
     * @param g       Graphics context.
     * @param xOffset Camera x offset.
     * @param yOffset Camera y offset.
     */
    public void draw(Graphics2D g, int xOffset, int yOffset) {
        float alpha = Math.max(0f, (float) life / totalLife);
        int sx = (int)(x - xOffset);
        int sy = (int)(y - yOffset);

        java.awt.geom.AffineTransform saved = g.getTransform();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g.setColor(colour);
        g.rotate(angle, sx, sy);

        // Draw a small star (two crossed rectangles)
        g.fillRect(sx - 5, sy - 1, 10, 3);
        g.fillRect(sx - 1, sy - 5, 3, 10);

        g.setTransform(saved);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
    }

    /** @return true if this particle has expired */
    public boolean isDead() { return life <= 0; }
}
