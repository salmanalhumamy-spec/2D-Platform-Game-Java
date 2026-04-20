package assignment;

import game2D.Animation;
import game2D.Sprite;
import game2D.TileMap;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.ImageIcon;

/**
 * Player - the penguin character controlled by the keyboard.
 * Extends Sprite with platform physics (gravity, jump, run),
 * separate left/right/idle/jump animations, and tile-map collision.
 *
 * @author Assignment
 */
public class Player extends Sprite {

    // ---- Physics constants ----
    /** Gravity acceleration in pixels per ms² */
    private static final float GRAVITY     = 0.0015f;
    /** Maximum fall speed in px/ms */
    private static final float MAX_FALL    = 0.6f;
    /** Run speed in px/ms */
    private static final float RUN_SPEED   = 0.18f;
    /** Jump initial velocity (negative = up) in px/ms */
    private static final float JUMP_VEL    = -0.55f;

    // ---- Animations ----
    private Animation animWalkRight;
    private Animation animWalkLeft;
    private Animation animIdle;
    private Animation animJump;

    // ---- State ----
    private boolean onGround   = false;
    private boolean facingRight = true;
    private boolean jumping    = false;

    // ---- Input flags ----
    private boolean moveLeft  = false;
    private boolean moveRight = false;
    private boolean jumpPressed = false;

    /** Player's health points (0 = game over). */
    private int health = 3;

    /** Invincibility timer after being hit (ms). */
    private long invincibleTimer = 0;
    private static final long INVINCIBLE_DURATION = 1500;

    /** Score accumulated. */
    private int score = 0;

    /** True for one frame when a jump starts - used to trigger sound. */
    private boolean justJumped = false;

    // Penguin sprite sheet: 307x57, 4 frames (widths: 76,76,76,79)
    private static final int[] PENGUIN_WIDTHS = {76, 76, 76, 79};
    private static final int   PENGUIN_H      = 57;

    /**
     * Constructs the Player, loading all animations from the penguin sprite sheet.
     *
     * @param sheetPath Path to penguin.png (307x57, 4 frames).
     */
    public Player(String sheetPath) {
        super(null);
        loadAnimations(sheetPath);
        anim   = animIdle;
        width  = PENGUIN_WIDTHS[0];
        height = PENGUIN_H;
    }

    /**
     * Loads all four animation states from the penguin sprite sheet.
     * The sheet is a single row of 4 frames with widths {76,76,76,79}.
     *
     * @param sheetPath Path to penguin.png.
     */
    private void loadAnimations(String sheetPath) {
        final int fw = PENGUIN_WIDTHS[0]; // use 76 for consistency; last frame clips 3px
        final int fh = PENGUIN_H;
        Image sheet = new ImageIcon(sheetPath).getImage();
        int cols = 4; // penguin sheet has exactly 4 frames

        // Extract individual frames using known widths
        Image[] frames = new Image[cols];
        for (int i = 0; i < cols; i++) {
            BufferedImage buf = new BufferedImage(fw, fh, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = buf.createGraphics();
            g.drawImage(sheet, -i * fw, 0, null);
            g.dispose();
            frames[i] = buf;
        }

        // Walk-right animation: all frames
        animWalkRight = new Animation();
        for (Image f : frames) animWalkRight.addFrame(f, 120);

        // Walk-left animation: horizontally flipped frames
        animWalkLeft = new Animation();
        for (Image f : frames) animWalkLeft.addFrame(flipH(f, fw, fh), 120);

        // Idle: first frame only
        animIdle = new Animation();
        animIdle.addFrame(frames[0], 500);

        // Jump: third frame (mid-stride pose)
        animJump = new Animation();
        animJump.addFrame(frames[Math.min(2, cols - 1)], 500);
    }

    /**
     * Flips an image horizontally.
     *
     * @param img  Source image.
     * @param w    Width.
     * @param h    Height.
     * @return Horizontally mirrored image.
     */
    private Image flipH(Image img, int w, int h) {
        BufferedImage buf = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = buf.createGraphics();
        g.drawImage(img, w, 0, -w, h, null);
        g.dispose();
        return buf;
    }

    /**
     * Updates player physics, animation, and tile-map collision.
     *
     * @param elapsed Time in ms since last frame.
     * @param map     The current tile map for collision checking.
     */
    public void update(long elapsed, TileMap map) {
        // Horizontal movement
        if (moveLeft)       { dx = -RUN_SPEED; facingRight = false; }
        else if (moveRight) { dx =  RUN_SPEED; facingRight = true;  }
        else                 { dx = 0; }

        // Gravity
        dy += GRAVITY * elapsed;
        if (dy > MAX_FALL) dy = MAX_FALL;

        // Jump
        justJumped = false;
        if (jumpPressed && onGround) {
            dy = JUMP_VEL;
            onGround = false;
            jumping = true;
            justJumped = true;
        }
        jumpPressed = false;

        // Move and resolve collisions
        moveAndCollide(elapsed, map);

        // Choose animation
        if (!onGround) {
            anim = animJump;
        } else if (moveLeft) {
            anim = animWalkLeft;
        } else if (moveRight) {
            anim = animWalkRight;
        } else {
            anim = animIdle;
        }

        anim.update(elapsed);

        // Invincibility countdown
        if (invincibleTimer > 0) invincibleTimer -= elapsed;
    }

    /**
     * Moves the player by velocity and resolves tile collisions using
     * separate horizontal and vertical passes to prevent corner sticking.
     *
     * @param elapsed Time in ms.
     * @param map     Tile map to collide against.
     */
    private void moveAndCollide(long elapsed, TileMap map) {
        int tw = map.getTileWidth();
        int th = map.getTileHeight();

        // --- Horizontal ---
        float newX = x + dx * elapsed;
        if (!collidesHorizontal(newX, y, tw, th, map)) {
            x = newX;
        } else {
            dx = 0;
        }

        // --- Vertical ---
        float newY = y + dy * elapsed;
        onGround = false;

        if (!collidesVertical(x, newY, tw, th, map)) {
            y = newY;
        } else {
            if (dy >= 0) {
                // Landing: snap to tile top
                y = (float)(Math.floor((y + height) / th) * th - height);
                onGround = true;
                jumping  = false;
            } else {
                // Hit ceiling: snap below tile
                y = (float)(Math.ceil(y / th) * th);
            }
            dy = 0;
        }

        // Always check if standing on solid ground (handles dy=0 case)
        if (!onGround) {
            int margin = 4;
            boolean groundBelow = map.isSolid(x + margin,         y + height + 1)
                    || map.isSolid(x + width / 2f,   y + height + 1)
                    || map.isSolid(x + width - margin, y + height + 1);
            if (groundBelow) {
                onGround = true;
                jumping  = false;
            }
        }
    }

    /**
     * Tests whether the player's bounding box at position (nx, y) overlaps any solid tile.
     *
     * @param nx  Proposed new x.
     * @param py  Current y.
     * @param tw  Tile width.
     * @param th  Tile height.
     * @param map Tile map.
     * @return true if there is a horizontal collision.
     */
    private boolean collidesHorizontal(float nx, float py, int tw, int th, TileMap map) {
        // Check left/right edges at top-middle-bottom of sprite
        int margin = 4;
        float testX = dx > 0 ? nx + width - margin : nx + margin;
        return map.isSolid(testX, py + margin)
                || map.isSolid(testX, py + height / 2f)
                || map.isSolid(testX, py + height - margin);
    }

    /**
     * Tests whether the player's bounding box at position (x, ny) overlaps any solid tile.
     *
     * @param px  Current x.
     * @param ny  Proposed new y.
     * @param tw  Tile width.
     * @param th  Tile height.
     * @param map Tile map.
     * @return true if there is a vertical collision.
     */
    private boolean collidesVertical(float px, float ny, int tw, int th, TileMap map) {
        int margin = 4;
        float testY = dy > 0 ? ny + height - margin : ny + margin;
        return map.isSolid(px + margin,          testY)
                || map.isSolid(px + width / 2f,      testY)
                || map.isSolid(px + width - margin,  testY);
    }

    /**
     * Called when the player is hit by an enemy.
     * Deducts health and starts the invincibility timer.
     */
    public void hit() {
        if (invincibleTimer > 0) return; // still invincible
        health--;
        invincibleTimer = INVINCIBLE_DURATION;
    }

    /**
     * Draws the player, blinking when invincible.
     *
     * @param g       Graphics context.
     * @param xOffset Camera x offset.
     * @param yOffset Camera y offset.
     */
    @Override
    public void draw(Graphics2D g, int xOffset, int yOffset) {
        // Blink during invincibility (every 100ms)
        if (invincibleTimer > 0 && (invincibleTimer / 100) % 2 == 0) return;
        super.draw(g, xOffset, yOffset);
    }

    // ---- Input handlers ----
    /** Signal that the left key has been pressed. */
    public void pressLeft()    { moveLeft  = true; }
    /** Signal that the right key has been pressed. */
    public void pressRight()   { moveRight = true; }
    /** Signal that the jump key has been pressed. */
    public void pressJump()    { jumpPressed = true; }
    /** Signal that the left key has been released. */
    public void releaseLeft()  { moveLeft  = false; }
    /** Signal that the right key has been released. */
    public void releaseRight() { moveRight = false; }

    // ---- Getters ----
    /** @return current health */
    public int  getHealth()    { return health; }
    /** @return current score */
    public int  getScore()     { return score; }
    /** @param points add to score */
    public void addScore(int points) { score += points; }
    /** @return true if player is on the ground */
    public boolean isOnGround() { return onGround; }
    /** @return true if currently invincible */
    public boolean isInvincible() { return invincibleTimer > 0; }

    /** @return true the frame a jump begins (for sound triggering) */
    public boolean justJumped() { return justJumped; }
    /** Set health (used for level resets). */
    public void setHealth(int h) { health = h; }

}