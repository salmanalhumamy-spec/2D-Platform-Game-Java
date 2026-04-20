package assignment;

import game2D.Animation;
import game2D.Sprite;
import game2D.TileMap;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.ImageIcon;

/**
 * Enemy - abstract base class for all computer-controlled sprites.
 * Provides shared physics (gravity, wall/edge reversal), a simple
 * finite-state machine (PATROL / CHASE / DEAD), and a common
 * draw/update interface.
 *
 * Subclasses implement their specific AI in {@link #updateAI}.
 *
 * @author Assignment
 */
public abstract class Enemy extends Sprite {

    /** AI states. */
    protected enum State { PATROL, CHASE, DEAD }

    /** Current AI state. */
    protected State state = State.PATROL;

    /** Pixels within which the enemy notices the player. */
    protected float detectionRange;

    /** Base movement speed in px/ms. */
    protected float patrolSpeed;

    /** Score awarded to the player on death. */
    protected int scoreValue;

    /** Countdown before the dead sprite is removed (ms). */
    private long deathTimer = 0;
    private static final long DEATH_DISPLAY_MS = 800;

    /**
     * Constructs an Enemy.
     *
     * @param anim           Sprite animation.
     * @param patrolSpeed    Movement speed during patrol (px/ms).
     * @param detectionRange Chase activation distance in pixels.
     * @param scoreValue     Points awarded on defeat.
     */
    public Enemy(Animation anim, float patrolSpeed, float detectionRange, int scoreValue) {
        super(anim);
        this.patrolSpeed    = patrolSpeed;
        this.detectionRange = detectionRange;
        this.scoreValue     = scoreValue;
        this.dx = patrolSpeed;
    }

    /** Rotation angle during death animation (degrees). */
    private float deathRotation = 0f;
    /** Alpha (opacity) during death animation. */
    private float deathAlpha = 1.0f;

    /**
     * Master update: handles death animation then delegates to subclass AI.
     *
     * @param elapsed Time in ms.
     * @param map     Current tile map.
     * @param player  Reference to the player.
     */
    public void update(long elapsed, TileMap map, Player player) {
        if (!active) return;
        anim.update(elapsed);

        if (state == State.DEAD) {
            deathTimer -= elapsed;
            // Spin and fade during death
            deathRotation += 0.02f * elapsed;  // rotate
            deathAlpha = Math.max(0f, (float) deathTimer / DEATH_DISPLAY_MS);
            // Float upward slightly
            y -= 0.05f * elapsed;
            if (deathTimer <= 0) active = false;
            return;
        }

        updateAI(elapsed, map, player);

        x += dx * elapsed;
        y += dy * elapsed;

        // Gravity
        dy += 0.0012f * elapsed;
        if (dy > 0.5f) dy = 0.5f;

        resolveVertical(map);
    }

    /**
     * Subclass-specific AI update. Called each frame when the enemy is alive.
     *
     * @param elapsed Time in ms.
     * @param map     Tile map.
     * @param player  The player sprite.
     */
    protected abstract void updateAI(long elapsed, TileMap map, Player player);

    /**
     * Snaps the enemy to the tile surface when falling into a solid tile.
     *
     * @param map Tile map.
     */
    protected void resolveVertical(TileMap map) {
        int margin = 4;
        if (dy >= 0) {
            if (map.isSolid(x + margin, y + height)
                    || map.isSolid(x + width - margin, y + height)) {
                int th = map.getTileHeight();
                y = (float)(Math.floor((y + height) / th) * th - height);
                dy = 0;
            }
        }
    }

    /**
     * Reverses horizontal direction when the enemy hits a wall or
     * is about to walk off a platform edge.
     *
     * @param map Tile map.
     */
    protected void reverseIfWallOrEdge(TileMap map) {
        int margin = 2;
        float frontX = dx > 0 ? x + width + margin : x - margin;

        if (map.isSolid(frontX, y + height / 2f)) {
            dx = -dx;
            return;
        }
        if (!map.isSolid(frontX, y + height + 4)) {
            dx = -dx;
        }
    }

    /**
     * Euclidean distance from this enemy's centre to the player's centre.
     *
     * @param player The player.
     * @return Distance in pixels.
     */
    protected float distanceTo(Player player) {
        float cx = x + width  / 2f;
        float cy = y + height / 2f;
        float px = player.getX() + player.getWidth()  / 2f;
        float py = player.getY() + player.getHeight() / 2f;
        return (float)Math.sqrt((cx - px) * (cx - px) + (cy - py) * (cy - py));
    }

    /**
     * Puts the enemy into the DEAD state; it will be removed after a short display delay.
     */
    public void die() {
        if (state == State.DEAD) return;
        state      = State.DEAD;
        deathTimer = DEATH_DISPLAY_MS;
        dx = 0;
        dy = 0;
    }

    /**
     * Draws the enemy. When dead: spins and fades out.
     * When chasing: red tint overlay.
     *
     * @param g       Graphics context.
     * @param xOffset Camera x offset.
     * @param yOffset Camera y offset.
     */
    @Override
    public void draw(Graphics2D g, int xOffset, int yOffset) {
        if (!active || anim == null) return;
        Image img = anim.getImage();
        if (img == null) return;

        int sx = (int)(x - xOffset);
        int sy = (int)(y - yOffset);
        int w  = getWidth();
        int h  = getHeight();

        if (state == State.DEAD) {
            // Death animation: spin + fade out
            java.awt.geom.AffineTransform saved = g.getTransform();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, deathAlpha));
            g.rotate(deathRotation, sx + w / 2.0, sy + h / 2.0);
            g.drawImage(img, sx, sy, w, h, null);
            g.setTransform(saved);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
        } else if (state == State.CHASE) {
            // Chase: red tint
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.85f));
            g.drawImage(img, sx, sy, null);
            g.setColor(new Color(255, 0, 0, 60));
            g.fillRect(sx, sy, w, h);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
        } else {
            g.drawImage(img, sx, sy, null);
        }
    }

    /** @return score awarded when this enemy is defeated */
    public int getScoreValue() { return scoreValue; }

    /** @return true if the enemy is in DEAD state */
    public boolean isDead() { return state == State.DEAD; }
}