package game2D;

import java.awt.*;

/**
 * Sprite - represents any moving game object with position, velocity,
 * animation, and basic bounding-box collision support.
 *
 * @author Assignment
 */
public class Sprite {

    /** The animation used to render this sprite. */
    protected Animation anim;

    /** World-space position (top-left of the sprite). */
    protected float x, y;

    /** Velocity in pixels per millisecond. */
    protected float dx, dy;

    /** Whether this sprite is active (alive) in the game. */
    protected boolean active = true;

    /** Width and height in pixels (set when animation is assigned). */
    protected int width, height;

    /**
     * Constructs a Sprite with a given animation.
     *
     * @param anim The animation to use for rendering.
     */
    public Sprite(Animation anim) {
        this.anim = anim;
    }

    /**
     * Updates the sprite's position and animation.
     *
     * @param elapsed Time in milliseconds since the last update.
     */
    public void update(long elapsed) {
        x += dx * elapsed;
        y += dy * elapsed;
        if (anim != null) anim.update(elapsed);
    }

    /**
     * Draws the sprite on screen using the given camera offset.
     *
     * @param g       Graphics context.
     * @param xOffset Horizontal camera offset (world-to-screen).
     * @param yOffset Vertical camera offset (world-to-screen).
     */
    public void draw(Graphics2D g, int xOffset, int yOffset) {
        if (!active || anim == null) return;
        Image img = anim.getImage();
        if (img != null) {
            g.drawImage(img, (int)(x - xOffset), (int)(y - yOffset), null);
        }
    }

    /**
     * Returns the screen-space bounding rectangle for collision detection.
     *
     * @param xOffset Camera x offset.
     * @param yOffset Camera y offset.
     * @return Rectangle in screen coordinates.
     */
    public Rectangle getBoundingRect(int xOffset, int yOffset) {
        return new Rectangle((int)(x - xOffset), (int)(y - yOffset), getWidth(), getHeight());
    }

    /**
     * Returns the world-space bounding rectangle.
     *
     * @return Rectangle in world coordinates.
     */
    public Rectangle getWorldRect() {
        return new Rectangle((int)x, (int)y, getWidth(), getHeight());
    }

    // ---- Getters / setters ----

    /** @return world x position */
    public float getX() { return x; }
    /** @return world y position */
    public float getY() { return y; }
    /** @param x new x position */
    public void setX(float x) { this.x = x; }
    /** @param y new y position */
    public void setY(float y) { this.y = y; }

    /** @return horizontal velocity (px/ms) */
    public float getDx() { return dx; }
    /** @return vertical velocity (px/ms) */
    public float getDy() { return dy; }
    /** @param dx horizontal velocity */
    public void setDx(float dx) { this.dx = dx; }
    /** @param dy vertical velocity */
    public void setDy(float dy) { this.dy = dy; }

    /** @return whether sprite is active */
    public boolean isActive() { return active; }
    /** @param active new active state */
    public void setActive(boolean active) { this.active = active; }

    /**
     * Returns the sprite's rendered width, preferring the animation image size.
     *
     * @return Width in pixels.
     */
    public int getWidth() {
        if (width > 0) return width;
        if (anim != null && anim.getImage() != null) return anim.getImage().getWidth(null);
        return 32;
    }

    /**
     * Returns the sprite's rendered height, preferring the animation image size.
     *
     * @return Height in pixels.
     */
    public int getHeight() {
        if (height > 0) return height;
        if (anim != null && anim.getImage() != null) return anim.getImage().getHeight(null);
        return 32;
    }

    /** @param w override width */
    public void setWidth(int w) { this.width = w; }
    /** @param h override height */
    public void setHeight(int h) { this.height = h; }

    /**
     * Replaces the current animation.
     *
     * @param anim New animation to use.
     */
    public void setAnimation(Animation anim) { this.anim = anim; }

    /** @return current animation */
    public Animation getAnimation() { return anim; }
}
