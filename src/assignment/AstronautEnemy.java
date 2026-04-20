package assignment;

import game2D.Animation;
import game2D.TileMap;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.ImageIcon;

/**
 * AstronautEnemy - a floating astronaut that hovers in place,
 * bobs up and down, and periodically fires a projectile at the player
 * when within detection range.
 *
 * Sprite sheet: walk.png (105x184), 5 columns x 2 rows, each frame 21x92.
 * Only the first row (5 frames) is used for the hover animation.
 *
 * AI behaviour:
 *   PATROL - hovers with a gentle sine-wave bob, does not move horizontally.
 *   CHASE  - continues hovering and shoots at the player every 3 seconds.
 *
 * @author Assignment
 */
public class AstronautEnemy extends Enemy {

    /** Frame dimensions for walk.png (105x184, 5 cols x 2 rows). */
    private static final int FRAME_W = 21;
    private static final int FRAME_H = 92;
    private static final int FRAME_COLS = 5;

    /** Time between shots in milliseconds. */
    private static final long SHOOT_INTERVAL = 3000;

    /** Countdown until the next shot is fired. */
    private long shootCooldown = SHOOT_INTERVAL;

    /** Flag consumed by Game.java each frame to spawn a projectile. */
    private boolean justShot = false;

    /**
     * Constructs an AstronautEnemy at the given world position.
     *
     * @param sheetPath Path to walk.png.
     * @param startX    World x start position.
     * @param startY    World y start position.
     */
    public AstronautEnemy(String sheetPath, float startX, float startY) {
        super(buildHoverAnim(sheetPath), 0.0f, 300f, 100);
        this.x = startX;
        this.y = startY;
        width  = FRAME_W;
        height = FRAME_H;
    }

    /**
     * Builds a hover animation from the first row of walk.png.
     *
     * @param path Path to walk.png.
     * @return Animation with 5 frames at 200ms each.
     */
    private static Animation buildHoverAnim(String path) {
        Image sheet = new ImageIcon(path).getImage();
        Animation a = new Animation();
        for (int i = 0; i < FRAME_COLS; i++) {
            BufferedImage buf = new BufferedImage(FRAME_W, FRAME_H, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = buf.createGraphics();
            g.drawImage(sheet, -i * FRAME_W, 0, null); // row 0
            g.dispose();
            a.addFrame(buf, 200);
        }
        return a;
    }

    /**
     * AI update: hover with a sine-wave bob; shoot at the player periodically
     * when within detection range.
     *
     * @param elapsed Time in ms.
     * @param map     Tile map (not used - astronaut ignores terrain).
     * @param player  The player.
     */
    @Override
    protected void updateAI(long elapsed, TileMap map, Player player) {
        // Gentle vertical bob using a sine wave
        dy = (float)(Math.sin(System.currentTimeMillis() * 0.002) * 0.05f);

        float dist = distanceTo(player);
        if (dist < detectionRange) {
            state = State.CHASE;
            shootCooldown -= elapsed;
            if (shootCooldown <= 0) {
                justShot      = true;
                shootCooldown = SHOOT_INTERVAL;
            }
        } else {
            state = State.PATROL;
        }
    }

    /**
     * Astronauts float - skip ground-collision resolution.
     *
     * @param map Tile map (ignored).
     */
    @Override
    protected void resolveVertical(TileMap map) { /* floats - no gravity */ }

    /**
     * Returns whether a projectile should be spawned this frame.
     * Resets the flag when consumed.
     *
     * @return true if a shot was triggered.
     */
    public boolean consumeShot() {
        if (justShot) {
            justShot = false;
            return true;
        }
        return false;
    }
}
