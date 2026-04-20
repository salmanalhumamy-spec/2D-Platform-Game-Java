package game2D;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferStrategy;

/**
 * GameCore - The base class for the game engine.
 * Provides the game loop, rendering pipeline, and input event handling.
 * All games should extend this class and implement the abstract methods.
 *
 * @author Handout base - extended for assignment
 */
public abstract class GameCore extends JFrame implements Runnable, KeyListener, MouseListener, MouseMotionListener {

    private static final long serialVersionUID = 1L;

    /** Target frames per second */
    protected static final int TARGET_FPS = 60;
    /** Milliseconds per frame */
    protected static final long PERIOD = 1000L / TARGET_FPS;

    private boolean running = false;
    private Thread gameThread;

    protected int screenWidth;
    protected int screenHeight;

    /**
     * Constructor - creates the game window.
     *
     * @param visible  whether to show the window immediately
     * @param width    screen width in pixels
     * @param height   screen height in pixels
     */
    public GameCore(boolean visible, int width, int height) {
        this.screenWidth = width;
        this.screenHeight = height;

        setTitle("Platform Game");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(width, height);
        setResizable(false);
        setVisible(visible);

        addKeyListener(this);
        addMouseListener(this);
        addMouseMotionListener(this);
    }

    /**
     * Starts the game loop in a new thread.
     */
    public void startGame() {
        running = true;
        gameThread = new Thread(this);
        gameThread.start();
    }

    /**
     * Main game loop - fixed timestep with sleep to target FPS.
     */
    @Override
    public void run() {
        long lastTime = System.currentTimeMillis();

        createBufferStrategy(2);

        while (running) {
            long now = System.currentTimeMillis();
            long elapsed = now - lastTime;
            lastTime = now;

            update(elapsed);

            BufferStrategy bs = getBufferStrategy();
            if (bs != null) {
                Graphics2D g = (Graphics2D) bs.getDrawGraphics();
                draw(g);
                g.dispose();
                bs.show();
            }

            long sleepTime = PERIOD - (System.currentTimeMillis() - now);
            if (sleepTime > 0) {
                try { Thread.sleep(sleepTime); } catch (InterruptedException ignored) {}
            }
        }
    }

    /**
     * Stops the game loop.
     */
    public void stopGame() {
        running = false;
    }

    /**
     * Called once per frame to update game logic.
     * @param elapsed milliseconds since last frame
     */
    public abstract void update(long elapsed);

    /**
     * Called once per frame to render the game.
     * @param g the Graphics2D context to draw to
     */
    public abstract void draw(Graphics2D g);

    /**
     * Called once at startup to initialise game objects.
     */
    public abstract void initialiseGame();

    // ---- KeyListener (subclasses override as needed) ----
    @Override public void keyTyped(KeyEvent e) {}
    @Override public void keyPressed(KeyEvent e) {}
    @Override public void keyReleased(KeyEvent e) {}

    // ---- MouseListener ----
    @Override public void mouseClicked(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}
    @Override public void mousePressed(MouseEvent e) {}
    @Override public void mouseReleased(MouseEvent e) {}

    // ---- MouseMotionListener ----
    @Override public void mouseDragged(MouseEvent e) {}
    @Override public void mouseMoved(MouseEvent e) {}

    /**
     * Utility: load an image from file.
     * @param filename path to image
     * @return loaded Image or null
     */
    public Image loadImage(String filename) {
        try {
            ImageIcon icon = new ImageIcon(filename);
            return icon.getImage();
        } catch (Exception e) {
            System.out.println("Failed to load image: " + filename);
            return null;
        }
    }

    /**
     * Draws a bordered rectangle - useful for UI elements.
     * @param g      graphics context
     * @param x      x position
     * @param y      y position
     * @param w      width
     * @param h      height
     * @param colour border colour
     */
    public void drawBorder(Graphics2D g, int x, int y, int w, int h, Color colour) {
        g.setColor(colour);
        g.drawRect(x, y, w, h);
    }
}
