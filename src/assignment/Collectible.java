package assignment;

import game2D.Sprite;
import game2D.Animation;

import java.awt.*;

/**
 * Collectible - a spinning coin that the player can collect for bonus points.
 * Bobs up and down using a sine wave and spins using colour cycling.
 * Disappears with a flash effect when collected.
 *
 * @author Assignment
 */
public class Collectible extends Sprite {

    /** Points awarded when collected. */
    private static final int POINTS = 100;

    /** Whether the player has already collected this item. */
    private boolean collected = false;

    /** Timer for the collection flash effect (ms). */
    private long collectFlash = 0;
    private static final long FLASH_DURATION = 300;

    /** Time accumulator for bob animation. */
    private long bobTime = 0;

    /** Base Y position for bobbing. */
    private float baseY;

    /** Colour rotation for spinning coin effect. */
    private float hue = 0f;

    /**
     * Constructs a Collectible coin at the given world position.
     *
     * @param x World x.
     * @param y World y.
     */
    public Collectible(float x, float y) {
        super(new Animation());
        this.x     = x;
        this.y     = y;
        this.baseY = y;
        this.width  = 16;
        this.height = 16;
        // Simple single-frame animation (drawn as shape, no image needed)
        anim.addFrame(new java.awt.image.BufferedImage(1, 1,
            java.awt.image.BufferedImage.TYPE_INT_ARGB), 500);
    }

    /**
     * Updates the bob animation and collection flash timer.
     *
     * @param elapsed Time in ms.
     */
    @Override
    public void update(long elapsed) {
        if (!active) return;
        bobTime += elapsed;
        hue = (hue + 0.002f * elapsed) % 1.0f;

        // Gentle sine bob
        y = baseY + (float)(Math.sin(bobTime * 0.003) * 5);

        if (collected) {
            collectFlash -= elapsed;
            if (collectFlash <= 0) active = false;
        }
    }

    /**
     * Draws the coin as a spinning golden circle with a shine highlight.
     * Shows a white flash burst when collected.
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

        if (collected) {
            // Flash burst on collection
            float alpha = (float) collectFlash / FLASH_DURATION;
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            g.setColor(Color.WHITE);
            int size = (int)(16 + (1 - alpha) * 20);
            g.fillOval(sx - size/2 + 8, sy - size/2 + 8, size, size);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
            return;
        }

        // Coin body - golden colour
        g.setColor(new Color(255, 200, 0));
        g.fillOval(sx, sy, 16, 16);

        // Inner shine
        g.setColor(new Color(255, 240, 100));
        g.fillOval(sx + 3, sy + 3, 7, 7);

        // Outline
        g.setColor(new Color(180, 130, 0));
        g.drawOval(sx, sy, 16, 16);
    }

    /**
     * Marks this collectible as collected, triggering the flash effect.
     */
    public void collect() {
        if (collected) return;
        collected    = true;
        collectFlash = FLASH_DURATION;
    }

    /** @return points awarded for collecting this item */
    public int getPoints() { return POINTS; }

    /** @return true if already collected */
    public boolean isCollected() { return collected; }
}
