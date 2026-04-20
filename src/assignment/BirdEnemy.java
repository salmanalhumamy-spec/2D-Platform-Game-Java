package assignment;

import game2D.Animation;
import game2D.TileMap;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.ImageIcon;

/**
 * BirdEnemy - a blue ground bird that patrols platforms and chases the
 * player when it comes within detection range.
 *
 * Sprite sheet: landbird.png (178x43), 4 frames of 44px each.
 *
 * AI behaviour:
 *   PATROL - walks left/right, reversing at walls and edges.
 *   CHASE  - moves toward the player at 1.4× patrol speed.
 *
 * @author Assignment
 */
public class BirdEnemy extends Enemy {

    /** Frame dimensions for landbird.png (178x43, 4 frames). */
    private static final int FRAME_W = 44;
    private static final int FRAME_H = 43;
    private static final int FRAME_COUNT = 4;

    /** Separate animations for each facing direction. */
    private Animation animRight;
    private Animation animLeft;

    /**
     * Constructs a BirdEnemy at the given world position.
     *
     * @param sheetPath Path to landbird.png.
     * @param startX    World x start position.
     * @param startY    World y start position.
     */
    public BirdEnemy(String sheetPath, float startX, float startY) {
        super(buildAnim(sheetPath, true), 0.10f, 200f, 50);
        this.x = startX;
        this.y = startY;
        width  = FRAME_W;
        height = FRAME_H;

        animRight = this.anim;
        animLeft  = buildAnim(sheetPath, false);
    }

    /**
     * Builds a walk animation from the landbird sprite sheet.
     *
     * @param path  Path to landbird.png.
     * @param right true = right-facing; false = left-facing (flipped).
     * @return Completed animation with 4 frames at 150ms each.
     */
    private static Animation buildAnim(String path, boolean right) {
        Image sheet = new ImageIcon(path).getImage();
        Animation a = new Animation();
        for (int i = 0; i < FRAME_COUNT; i++) {
            BufferedImage buf = new BufferedImage(FRAME_W, FRAME_H, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = buf.createGraphics();
            if (right) {
                g.drawImage(sheet, -i * FRAME_W, 0, null);
            } else {
                // Flip horizontally by drawing with negative width
                g.drawImage(sheet, FRAME_W, 0, -FRAME_W, FRAME_H,
                        i * FRAME_W, 0, i * FRAME_W + FRAME_W, FRAME_H, null);
            }
            g.dispose();
            a.addFrame(buf, 150);
        }
        return a;
    }

    /** Whether bird is currently on the ground (used for jump logic). */
    private boolean onGround = false;

    /**
     * AI update: patrols and reverses at walls/edges; chases player when close.
     * When chasing, jumps over pipes it encounters instead of reversing.
     *
     * @param elapsed Time in ms.
     * @param map     Tile map for environment queries.
     * @param player  The player.
     */
    @Override
    protected void updateAI(long elapsed, TileMap map, Player player) {
        float dist = distanceTo(player);

        if (dist < detectionRange) {
            state = State.CHASE;
            float chaseSpeed = patrolSpeed * 1.4f;
            dx = (player.getX() > x) ? chaseSpeed : -chaseSpeed;

            // Jump over obstacles when chasing instead of reversing
            float frontX = dx > 0 ? x + width + 2 : x - 2;
            boolean wallAhead = map.isSolid(frontX, y + height / 2f);
            if (wallAhead && dy == 0) {
                dy = -0.4f; // jump!
                onGround = false;
            }
        } else {
            state = State.PATROL;
            reverseIfWallOrEdge(map);
        }

        anim = (dx >= 0) ? animRight : animLeft;
    }

    /**
     * Override vertical collision to track onGround for jump logic.
     *
     * @param map Tile map.
     */
    @Override
    protected void resolveVertical(TileMap map) {
        int margin = 4;
        if (dy >= 0) {
            if (map.isSolid(x + margin, y + height)
                    || map.isSolid(x + width - margin, y + height)) {
                int th = map.getTileHeight();
                y = (float)(Math.floor((y + height) / th) * th - height);
                dy = 0;
                onGround = true;
            }
        } else {
            onGround = false;
        }
    }
}