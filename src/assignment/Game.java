package assignment;

import game2D.*;

import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;

/**
 * Game - the main class for "Penguin Platform Adventure".
 * Extends GameCore to provide the game loop, and implements all
 * assignment requirements:
 *
 *   Animations    - penguin walk/idle/jump, bird patrol, astronaut hover
 *   Sprites       - player + 2 enemy types + projectiles
 *   Collision     - multi-point bounding-box, stomp vs side-hit
 *   Tile maps     - 2 levels loaded from .txt files
 *   Parallax      - 2-layer cloud scrolling at different speeds
 *   Sounds        - WAV playback; custom echo filter on hit/shoot
 *   MIDI          - background theme (loaded if theme.mid exists)
 *   Input         - keyboard (move/jump/music toggle/escape) + mouse click
 *   HUD           - health, score, enemy count, level, controls hint
 *   Game states   - MENU, PLAYING, DEAD, WIN
 *
 * @author Assignment
 */
public class Game extends GameCore {

    // ---- Screen ----
    private static final int SCREEN_W = 800;
    private static final int SCREEN_H = 400;

    // ---- Resource roots ----
    private static final String SPRITES = "res/sprites/";
    private static final String SOUNDS  = "res/sounds/";
    private static final String MAPS    = "res/maps/";

    // ---- Game state machine ----
    private enum GameState { MENU, PLAYING, DEAD, WIN }
    private GameState gameState = GameState.MENU;

    // ---- Level tracking ----
    private int currentLevel = 1;
    private static final int MAX_LEVELS = 2;

    // ---- World objects ----
    private Player                player;
    private ArrayList<Enemy>      enemies     = new ArrayList<>();
    private ArrayList<Projectile> projectiles = new ArrayList<>();
    private ArrayList<Particle>     particles   = new ArrayList<>();
    private ArrayList<Collectible>  collectibles = new ArrayList<>();

    // ---- World & camera ----
    private TileMap            tileMap;
    private ParallaxBackground background;
    private int xOffset = 0;
    private int yOffset = 0;

    // ---- Sounds ----
    private Sound soundCaw;      // bird caw (original)
    private Sound soundJump;     // player jump
    private Sound soundHit;      // player hit by enemy
    private Sound soundStomp;    // player stomps enemy
    private Sound soundDie;      // player dies
    private Sound soundLevelUp;  // level complete
    private Sound soundWin;      // game won
    private MidiPlayer midi;

    // ---- Fonts ----
    private Font hudFont;
    private Font bigFont;

    // ---- Mouse (for UI click) ----
    private int mouseX, mouseY;

    // ---- Score multiplier (combo kills) ----
    private int  comboCount     = 0;
    private long comboTimer     = 0;
    private static final long COMBO_WINDOW = 2000; // ms between kills to chain combo

    // ---- Sound cooldown: prevent caw from firing every frame ----
    private long soundCooldown = 0;
    private static final long SOUND_MIN_GAP = 300; // ms between sounds

    // =========================================================
    //  Entry point
    // =========================================================

    /**
     * Launches the game.
     *
     * @param args Command-line arguments (unused).
     */
    public static void main(String[] args) {
        Game game = new Game();
        game.initialiseGame();
        game.startGame();
    }

    /**
     * Constructs the game window.
     */
    public Game() {
        super(true, SCREEN_W, SCREEN_H);
        setTitle("Penguin Platform Adventure");
    }

    // =========================================================
    //  Initialisation
    // =========================================================

    /**
     * Called once at startup. Loads all shared resources and shows the menu.
     */
    @Override
    public void initialiseGame() {
        hudFont = new Font("Arial", Font.BOLD, 16);
        bigFont = new Font("Arial", Font.BOLD, 36);

        // Load all sound effects
        soundCaw     = new Sound(SOUNDS + "caw.wav");
        soundJump    = new Sound(SOUNDS + "jump.wav");
        soundHit     = new Sound(SOUNDS + "hit.wav");
        soundStomp   = new Sound(SOUNDS + "stomp.wav");
        soundDie     = new Sound(SOUNDS + "die.wav");
        soundLevelUp = new Sound(SOUNDS + "levelup.wav");
        soundWin     = new Sound(SOUNDS + "win.wav");

        // MIDI - load only if the file exists
        midi = new MidiPlayer();
        java.io.File midiFile = new java.io.File(SOUNDS + "theme.mid");
        if (midiFile.exists()) {
            midi.load(SOUNDS + "theme.mid");
            midi.play(true);
        }
    }

    /**
     * Loads a complete level: tile map, parallax background, player, and enemies.
     * Resets the projectile list and camera.
     *
     * @param level Level number (1 or 2).
     */
    private void loadLevel(int level) {
        enemies.clear();
        projectiles.clear();
        particles.clear();
        collectibles.clear();
        comboCount = 0;
        comboTimer = 0;
        xOffset = 0;
        yOffset = 0;

        String mapFile = MAPS + "level" + level + ".txt";
        tileMap = new TileMap(mapFile, SPRITES);

        // Two parallax cloud layers at different scroll speeds
        background = new ParallaxBackground(SCREEN_W, SCREEN_H);
        background.addLayer(SPRITES + "cloud.png", 0.2f,  120);
        background.addLayer(SPRITES + "cloud.png", 0.35f, 180);

        // Player starts near the left, a few tiles from the bottom
        player = new Player(SPRITES + "penguin.png");
        player.setX(10); // Start in clear area before first pipe
        // Spawn standing at the bottom of the screen before first pipe
        player.setY(tileMap.getPixelHeight() - player.getHeight() - 5);

        spawnEnemies(level);
        spawnCollectibles(level);
    }

    /**
     * Spawns enemies at layout-appropriate positions for the given level.
     * Uses lists rather than individual variables so counts can be extended easily.
     *
     * @param level Level number.
     */
    /**
     * Spawns collectible coins between pipes for the player to collect.
     *
     * @param level Level number.
     */
    private void spawnCollectibles(int level) {
        int tileH    = tileMap.getTileHeight();
        int pipeTopY = 9 * tileH;
        // Place coins floating above pipes at mid-gap positions
        int[] coinX = {290, 540, 790, 1050, 1300};
        for (int cx : coinX) {
            collectibles.add(new Collectible(cx, pipeTopY - 60));
        }
        if (level == 2) {
            int[] coinX2 = {170, 420, 670, 920, 1170, 1420};
            for (int cx : coinX2) {
                collectibles.add(new Collectible(cx, pipeTopY - 80));
            }
        }
    }

    private void spawnEnemies(int level) {
        // Pipe top is at row 9 (y=288). Birds sit ON TOP of pipes.
        // tileH=32, pipeTopRow=9, so pipeTopY = 9*32 = 288
        int tileH    = tileMap.getTileHeight();
        int pipeTopY = 9 * tileH;                      // 288px  = top of pipe
        float birdY  = pipeTopY - 43f;                 // 245px  = bird on pipe top
        float astroY = pipeTopY - 92f - 30f;           // 166px  = astronaut floating above

        // Pipe X positions (col 5, 13, 21, 29, 37, 45, 53) = x 160,416,672,928,1184,1440,1696
        int[] pipeX = {160, 416, 672, 928, 1184, 1440, 1696};

        if (level == 1) {
            // Birds on pipes 1, 3, 5 (skip first pipe so player has room)
            enemies.add(new BirdEnemy(SPRITES + "landbird.png", pipeX[1], birdY));
            enemies.add(new BirdEnemy(SPRITES + "landbird.png", pipeX[3], birdY));
            enemies.add(new BirdEnemy(SPRITES + "landbird.png", pipeX[5], birdY));
            // One astronaut hovering between pipes 2 and 3
            enemies.add(new AstronautEnemy(SPRITES + "walk.png", pipeX[2] + 80, astroY));
        }

        if (level == 2) {
            // Birds on every pipe
            for (int px : pipeX) {
                enemies.add(new BirdEnemy(SPRITES + "landbird.png", px, birdY));
            }
            // Two astronauts
            enemies.add(new AstronautEnemy(SPRITES + "walk.png", pipeX[1] + 100, astroY));
            enemies.add(new AstronautEnemy(SPRITES + "walk.png", pipeX[4] + 100, astroY));
        }
    }

    // =========================================================
    //  Game Loop - Update
    // =========================================================

    /**
     * Called every frame to advance game logic.
     *
     * @param elapsed Milliseconds since last frame.
     */
    @Override
    public void update(long elapsed) {
        if (gameState == GameState.PLAYING) {
            updatePlaying(elapsed);
        }
        // All other states wait for key/mouse input
    }

    /**
     * Core gameplay update: physics, AI, projectiles, collision, camera.
     *
     * @param elapsed Time in ms.
     */
    private void updatePlaying(long elapsed) {
        // Tick sound cooldown
        if (soundCooldown > 0) soundCooldown -= elapsed;

        // Update player with tile-map physics
        player.update(elapsed, tileMap);

        // Play jump sound - direct call, no cooldown gate
        if (player.justJumped()) {
            soundJump.play();
        }

        // Update each enemy; collect projectile spawns from astronauts
        for (Enemy e : enemies) {
            e.update(elapsed, tileMap, player);

            if (e instanceof AstronautEnemy) {
                AstronautEnemy ae = (AstronautEnemy) e;
                if (ae.consumeShot()) {
                    spawnProjectile(ae);
                }
            }
        }

        // Update all active projectiles
        for (Projectile p : projectiles) {
            p.update(elapsed, tileMap);
        }

        // Update particles
        for (Particle p : particles) p.update(elapsed);
        particles.removeIf(Particle::isDead);

        // Update collectibles
        for (Collectible c : collectibles) c.update(elapsed);

        // Check player-collectible collisions
        Rectangle pr = player.getWorldRect();
        for (Collectible c : collectibles) {
            if (!c.isCollected() && pr.intersects(c.getWorldRect())) {
                c.collect();
                player.addScore(c.getPoints());
                spawnParticles(c.getX() + 8, c.getY() + 8, 1);
                soundStomp.play();
            }
        }
        collectibles.removeIf(c -> !c.isActive());

        // Tick combo timer
        if (comboTimer > 0) {
            comboTimer -= elapsed;
            if (comboTimer <= 0) comboCount = 0;
        }

        // Collision detection
        handleEnemyCollisions();
        handleProjectileCollisions();

        // Remove dead/inactive objects
        enemies.removeIf(e -> !e.isActive());
        projectiles.removeIf(p -> !p.isActive());

        // Camera smooth-scroll centred on player
        updateCamera();

        // Clamp player inside world bounds
        clampPlayer();

        // Check for level complete or game over
        checkLevelComplete();
        if (player.getHealth() <= 0 && gameState == GameState.PLAYING) {
            gameState = GameState.DEAD;
            soundDie.play();
        }
    }

    /**
     * Creates a projectile fired from the enemy's centre toward the player's centre.
     *
     * @param enemy The shooting astronaut.
     */
    private void spawnProjectile(AstronautEnemy enemy) {
        float ex = enemy.getX() + enemy.getWidth()  / 2f;
        float ey = enemy.getY() + enemy.getHeight() / 2f;
        float px = player.getX() + player.getWidth()  / 2f;
        float py = player.getY() + player.getHeight() / 2f;
        projectiles.add(new Projectile(ex, ey, px, py, 0.25f));
        // Play caw with echo filter (novel sound effect)
        soundCaw.playWithEcho(0.4f, 80);
    }

    /**
     * Checks collisions between the player and all active enemies.
     *
     * Stomping (player falling onto enemy top) defeats the enemy and
     * bounces the player. Any other overlap hurts the player.
     *
     * Multiple collision points are tested (multi-level analysis):
     *   1. Broad phase  - bounding-box overlap via Rectangle.intersects()
     *   2. Narrow phase - positional check for stomp vs side-hit
     */
    private void handleEnemyCollisions() {
        Rectangle playerRect = player.getWorldRect();

        for (Enemy e : enemies) {
            if (!e.isActive() || e.isDead()) continue;

            // Broad phase
            if (!playerRect.intersects(e.getWorldRect())) continue;

            // Narrow phase: stomp = player moving downward AND feet near enemy top
            float playerFeet = player.getY() + player.getHeight();
            float enemyTop   = e.getY();
            boolean stomping = (player.getDy() > 0) && (playerFeet <= enemyTop + 14);

            if (stomping) {
                e.die();
                // Score multiplier: chain kills within COMBO_WINDOW
                comboCount++;
                comboTimer = COMBO_WINDOW;
                int points = e.getScoreValue() * comboCount;
                player.addScore(points);
                player.setDy(-0.3f); // bounce
                soundStomp.play();
                // Spawn star particles at enemy centre
                spawnParticles(e.getX() + e.getWidth() / 2f,
                        e.getY() + e.getHeight() / 2f, comboCount);
            } else {
                player.hit();
                soundHit.playWithEcho(0.4f, 80);
            }
        }
    }

    /**
     * Checks collisions between the player and active projectiles.
     * Uses bounding-box intersection (broad phase only - projectiles are small).
     */
    private void handleProjectileCollisions() {
        Rectangle playerRect = player.getWorldRect();
        for (Projectile p : projectiles) {
            if (!p.isActive()) continue;
            if (playerRect.intersects(p.getWorldRect())) {
                player.hit();
                p.setActive(false);
                soundHit.play();
            }
        }
    }

    /**
     * Smooth-scrolls the camera to keep the player roughly centred.
     * Uses linear interpolation (lerp) for fluid movement.
     * Clamps to world bounds so empty space is never shown.
     */
    private void updateCamera() {
        int targetX = (int)(player.getX() + player.getWidth()  / 2 - SCREEN_W / 2);

        xOffset += (targetX - xOffset) / 8;
        xOffset = Math.max(0, Math.min(xOffset, tileMap.getPixelWidth() - SCREEN_W));

        // Lock Y camera - no vertical scrolling so HUD stays at top
        yOffset = Math.max(0, tileMap.getPixelHeight() - SCREEN_H);
    }

    /**
     * Prevents the player from walking outside the world boundaries.
     */
    private void clampPlayer() {
        // Left/right bounds
        if (player.getX() < 0) player.setX(0);
        if (player.getX() + player.getWidth() > tileMap.getPixelWidth()) {
            player.setX(tileMap.getPixelWidth() - player.getWidth());
        }
        // Fell off bottom of screen = instant death
        if (player.getY() > tileMap.getPixelHeight() + 50) {
            player.hit();
            player.hit();
            player.hit(); // remove all health
        }
    }

    /**
     * Advances to the next level when the player reaches the right edge of the world.
     * Triggers WIN state after the final level.
     */
    private void checkLevelComplete() {
        if (player.getX() + player.getWidth() >= tileMap.getPixelWidth() - 10) {
            if (currentLevel < MAX_LEVELS) {
                currentLevel++;
                soundLevelUp.play();
                loadLevel(currentLevel);
            } else {
                gameState = GameState.WIN;
                soundWin.play();
            }
        }
    }

    // =========================================================
    //  Game Loop - Draw
    // =========================================================

    /**
     * Renders the current frame.
     *
     * @param g Graphics2D context.
     */
    @Override
    public void draw(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        switch (gameState) {
            case MENU:
                drawMenu(g);
                break;
            case PLAYING:
                drawWorld(g);
                drawHUD(g);  // Draw HUD last, outside drawWorld
                break;
            case DEAD:
                drawWorld(g);
                drawHUD(g);
                drawOverlay(g, "GAME OVER", Color.RED,
                        "Score: " + (player != null ? player.getScore() : 0),
                        "Press ENTER or click to Restart");
                break;
            case WIN:
                drawWorld(g);
                drawHUD(g);
                drawOverlay(g, "YOU WIN!", Color.YELLOW,
                        "Final Score: " + player.getScore(),
                        "Press ENTER or click to Play Again");
                break;
        }
    }

    private void drawWorld(Graphics2D g) {
        background.draw(g, xOffset);
        tileMap.draw(g, xOffset, yOffset, SCREEN_W, SCREEN_H);

        for (Enemy e      : enemies)     e.draw(g, xOffset, yOffset);
        for (Projectile p : projectiles) p.draw(g, xOffset, yOffset);
        player.draw(g, xOffset, yOffset);

        // Draw collectibles
        for (Collectible c : collectibles) c.draw(g, xOffset, yOffset);

        // Draw particles on top of sprites
        for (Particle p : particles) p.draw(g, xOffset, yOffset);
        // HUD is drawn in draw() after this, not here
    }

    /**
     * Draws the heads-up display: health hearts, score, level, enemy count,
     * and a controls hint at the bottom.
     *
     * @param g Graphics context.
     */
    private void drawHUD(Graphics2D g) {
        // The BufferStrategy draws from y=0 which includes the JFrame title bar.
        // getInsets().top gives us the title bar height so we draw below it.
        int top = getInsets().top;

        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));

        // Black bar just below title bar
        g.setColor(new Color(0, 0, 0, 220));
        g.fillRect(0, top, SCREEN_W, 36);
        g.setColor(new Color(80, 80, 80));
        g.drawLine(0, top + 35, SCREEN_W, top + 35);

        // Restart button
        boolean hover = hudRestartBtn.contains(mouseX, mouseY - top);
        g.setColor(hover ? new Color(255, 80, 80) : new Color(180, 40, 40));
        g.fillRoundRect(8, top + 6, 75, 24, 8, 8);
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 13));
        g.drawString("Restart", 14, top + 22);

        // Level - centre
        g.setFont(new Font("Arial", Font.BOLD, 16));
        g.setColor(Color.WHITE);
        String lvlStr = "Level " + currentLevel + " / " + MAX_LEVELS;
        FontMetrics fmL = g.getFontMetrics();
        g.drawString(lvlStr, (SCREEN_W - fmL.stringWidth(lvlStr)) / 2, top + 23);

        // Score + combo multiplier
        g.setFont(new Font("Arial", Font.BOLD, 16));
        String scoreStr;
        if (comboCount > 1) {
            scoreStr = "x" + comboCount + "  Score: " + player.getScore();
            g.setColor(new Color(255, 160, 0)); // orange for combo
        } else {
            scoreStr = "Score: " + player.getScore();
            g.setColor(Color.YELLOW);
        }
        FontMetrics fmS = g.getFontMetrics();
        g.drawString(scoreStr, SCREEN_W - fmS.stringWidth(scoreStr) - 95, top + 23);

        // Hearts - far right (3 always shown)
        for (int i = 0; i < 3; i++) {
            int hx = SCREEN_W - 26 - i * 27;
            int hy = top + 7;
            if (i < player.getHealth()) {
                g.setColor(new Color(220, 20, 20));
                g.fillOval(hx, hy, 22, 22);
                g.setColor(new Color(150, 0, 0));
                g.drawOval(hx, hy, 22, 22);
            } else {
                g.setColor(new Color(50, 50, 50));
                g.fillOval(hx, hy, 22, 22);
                g.setColor(new Color(100, 100, 100));
                g.drawOval(hx, hy, 22, 22);
            }
        }

        // Controls hint at very bottom
        g.setColor(new Color(200, 200, 200, 160));
        g.setFont(new Font("Arial", Font.PLAIN, 11));
        g.drawString("← → move   SPACE jump   M music   ESC menu",
                10, top + SCREEN_H - 6);
    }

    /**
     * Draws the main menu screen with gradient background and instructions.
     *
     * @param g Graphics context.
     */
    private void drawMenu(Graphics2D g) {
        GradientPaint grad = new GradientPaint(
                0, 0,        new Color(20, 60, 140),
                0, SCREEN_H, new Color(5,  20,  60));
        g.setPaint(grad);
        g.fillRect(0, 0, SCREEN_W, SCREEN_H);
        g.setPaint(null);

        g.setColor(Color.WHITE);
        g.setFont(bigFont);
        drawCentred(g, "Penguin Platform Adventure", SCREEN_H / 2 - 70);

        g.setFont(hudFont);
        g.setColor(new Color(200, 220, 255));
        drawCentred(g, "Guide the penguin through 2 levels of pipe-filled danger!", SCREEN_H / 2 - 20);
        drawCentred(g, "Arrow keys / WASD to move    SPACE / W to jump", SCREEN_H / 2 + 15);
        drawCentred(g, "Stomp on enemies to defeat them.", SCREEN_H / 2 + 40);
        drawCentred(g, "Reach the right side of each level to advance.", SCREEN_H / 2 + 62);

        g.setColor(Color.YELLOW);
        g.setFont(new Font("Arial", Font.BOLD, 22));
        drawCentred(g, "Press ENTER or click to Start", SCREEN_H / 2 + 110);
    }

    /**
     * Draws a dimmed overlay with a title and two subtitle lines.
     * Used for DEAD and WIN states.
     *
     * @param g       Graphics context.
     * @param title   Large title text.
     * @param colour  Title colour.
     * @param line1   First subtitle line.
     * @param line2   Second subtitle line (prompt).
     */
    /** Screen-space bounds of the restart button (used for mouse click). */
    private Rectangle restartButtonRect = new Rectangle(SCREEN_W/2 - 90, SCREEN_H/2 + 60, 180, 40);

    /** HUD restart button (top-left, always visible during gameplay). */
    private Rectangle hudRestartBtn = new Rectangle(8, 6, 75, 24);

    private void drawOverlay(Graphics2D g, String title, Color colour,
                             String line1, String line2) {
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRect(0, 0, SCREEN_W, SCREEN_H);

        g.setColor(colour);
        g.setFont(bigFont);
        drawCentred(g, title, SCREEN_H / 2 - 30);

        g.setColor(Color.WHITE);
        g.setFont(hudFont);
        drawCentred(g, line1, SCREEN_H / 2 + 15);

        // ── Restart button ──────────────────────────────────────────
        boolean hover = restartButtonRect.contains(mouseX, mouseY);
        g.setColor(hover ? new Color(255, 220, 0) : new Color(200, 160, 0));
        g.fillRoundRect(restartButtonRect.x, restartButtonRect.y,
                restartButtonRect.width, restartButtonRect.height, 12, 12);
        g.setColor(Color.BLACK);
        g.setFont(new Font("Arial", Font.BOLD, 18));
        drawCentred(g, "▶  Play Again", SCREEN_H / 2 + 86);

        g.setColor(new Color(180, 180, 180));
        g.setFont(new Font("Arial", Font.PLAIN, 12));
        drawCentred(g, line2, SCREEN_H / 2 + 120);
    }

    /**
     * Helper: draws a string horizontally centred on screen at the given y.
     *
     * @param g    Graphics context.
     * @param text Text to draw.
     * @param y    Baseline y coordinate.
     */
    private void drawCentred(Graphics2D g, String text, int y) {
        FontMetrics fm = g.getFontMetrics();
        int x = (SCREEN_W - fm.stringWidth(text)) / 2;
        g.drawString(text, x, y);
    }

    // =========================================================
    //  Input
    // =========================================================

    /**
     * Handles key-press events for player movement and game-state transitions.
     *
     * @param e The key event.
     */
    @Override
    public void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();

        if (gameState == GameState.MENU || gameState == GameState.DEAD
                || gameState == GameState.WIN) {
            if (k == KeyEvent.VK_ENTER) startNewGame();
            return;
        }

        // In-game controls
        if (k == KeyEvent.VK_LEFT  || k == KeyEvent.VK_A) player.pressLeft();
        if (k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_D) player.pressRight();
        if (k == KeyEvent.VK_SPACE || k == KeyEvent.VK_UP || k == KeyEvent.VK_W) {
            player.pressJump();
        }
        if (k == KeyEvent.VK_M) toggleMusic();
        if (k == KeyEvent.VK_ESCAPE) gameState = GameState.MENU;
    }

    /**
     * Handles key-release events to stop player movement.
     *
     * @param e The key event.
     */
    @Override
    public void keyReleased(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.VK_LEFT  || k == KeyEvent.VK_A) player.releaseLeft();
        if (k == KeyEvent.VK_RIGHT || k == KeyEvent.VK_D) player.releaseRight();
    }

    /**
     * Tracks the current mouse position for potential future UI use.
     *
     * @param e Mouse-moved event.
     */
    @Override
    public void mouseMoved(MouseEvent e) {
        mouseX = e.getX();
        mouseY = e.getY();
    }

    /**
     * Handles mouse clicks: clicking anywhere on overlay screens starts the game.
     *
     * @param e Mouse click event.
     */
    @Override
    public void mouseClicked(MouseEvent e) {
        // HUD restart button always works during gameplay
        if (gameState == GameState.PLAYING && hudRestartBtn.contains(e.getX(), e.getY())) {
            startNewGame();
            return;
        }
        if (gameState == GameState.MENU) {
            startNewGame();
            return;
        }
        if (gameState == GameState.DEAD || gameState == GameState.WIN) {
            if (restartButtonRect.contains(e.getX(), e.getY())
                    || gameState == GameState.WIN) {
                startNewGame();
            }
        }
    }

    /**
     * Resets level tracking and starts from level 1.
     */

    /**
     * Plays the caw sound only if the cooldown has elapsed.
     * Prevents the same sound firing every frame during collision.
     *
     * @param withEcho true to apply the echo filter.
     */
    private void playSound(boolean withEcho) {
        if (soundCooldown > 0) return;
        if (withEcho) soundCaw.playWithEcho(0.4f, 80);
        else          soundCaw.play();
        soundCooldown = SOUND_MIN_GAP;
    }
    /**
     * Spawns a burst of star particles at the given world position.
     * More particles spawn for higher combo counts.
     *
     * @param wx    World x centre of burst.
     * @param wy    World y centre of burst.
     * @param combo Current combo count (affects number of particles).
     */
    private void spawnParticles(float wx, float wy, int combo) {
        Color[] colours = {Color.YELLOW, Color.ORANGE, Color.WHITE,
                new Color(255, 200, 0), new Color(255, 100, 0)};
        int count = 6 + combo * 3;
        for (int i = 0; i < count; i++) {
            Color c = colours[(int)(Math.random() * colours.length)];
            particles.add(new Particle(wx, wy, c));
        }
    }

    private void startNewGame() {
        currentLevel = 1;
        soundCooldown = 0;
        loadLevel(currentLevel);
        gameState = GameState.PLAYING;
    }

    /**
     * Toggles background MIDI music on/off (press M).
     */
    private void toggleMusic() {
        if (midi.isPlaying()) midi.pause();
        else midi.resume();
    }
}