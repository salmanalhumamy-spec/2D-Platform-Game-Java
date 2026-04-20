package game2D;

import java.awt.Image;
import java.util.ArrayList;
import javax.swing.ImageIcon;

/**
 * Animation - manages a sequence of image frames for sprite animation.
 * Supports loading from sprite sheets or individual files.
 *
 * @author Handout base - extended for assignment
 */
public class Animation {

    /** A single frame in the animation. */
    private class AnimFrame {
        Image image;
        long endTime; // absolute time this frame ends

        AnimFrame(Image image, long endTime) {
            this.image = image;
            this.endTime = endTime;
        }
    }

    private ArrayList<AnimFrame> frames = new ArrayList<>();
    private int currentFrame = 0;
    private long animTime = 0;
    private long totalDuration = 0;
    private boolean paused = false;
    private float speed = 1.0f;

    /**
     * Adds a frame to the animation.
     * @param image    the frame image
     * @param duration how long (ms) this frame displays
     */
    public void addFrame(Image image, long duration) {
        totalDuration += duration;
        frames.add(new AnimFrame(image, totalDuration));
    }

    /**
     * Loads all frames from a sprite sheet.
     * @param filename  path to the sprite sheet
     * @param frameW    width of each frame
     * @param frameH    height of each frame
     * @param duration  duration per frame in ms
     */
    public void loadAnimationFromSheet(String filename, int frameW, int frameH, long duration) {
        Image sheet = new ImageIcon(filename).getImage();
        int cols = sheet.getWidth(null) / frameW;
        int rows = sheet.getHeight(null) / frameH;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                // Extract sub-image using a BufferedImage crop
                java.awt.image.BufferedImage buf =
                    new java.awt.image.BufferedImage(frameW, frameH, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                java.awt.Graphics2D g = buf.createGraphics();
                g.drawImage(sheet, -c * frameW, -r * frameH, null);
                g.dispose();
                addFrame(buf, duration);
            }
        }
    }

    /**
     * Loads animation frames from a numbered series of image files.
     * e.g. "images/walk" with count=4 loads walk1.png, walk2.png, ...
     *
     * @param baseName  base filename without number/extension
     * @param count     number of frames
     * @param duration  duration per frame in ms
     * @param w         frame width (unused - kept for API compatibility)
     * @param h         frame height (unused - kept for API compatibility)
     */
    public void loadAnimationSeries(String baseName, int count, long duration, int w, int h) {
        for (int i = 1; i <= count; i++) {
            Image img = new ImageIcon(baseName + i + ".png").getImage();
            addFrame(img, duration);
        }
    }

    /**
     * Updates the animation by the elapsed time.
     * @param elapsed milliseconds since last update
     */
    public void update(long elapsed) {
        if (paused || frames.isEmpty()) return;
        animTime += (long)(elapsed * speed);
        if (animTime >= totalDuration) {
            animTime = animTime % totalDuration;
        }
        // find the correct frame
        for (int i = 0; i < frames.size(); i++) {
            if (animTime < frames.get(i).endTime) {
                currentFrame = i;
                break;
            }
        }
    }

    /** @return the current frame image */
    public Image getImage() {
        if (frames.isEmpty()) return null;
        return frames.get(currentFrame).image;
    }

    /** @return width of the current frame image */
    public int getWidth() {
        Image img = getImage();
        return img == null ? 0 : img.getWidth(null);
    }

    /** @return height of the current frame image */
    public int getHeight() {
        Image img = getImage();
        return img == null ? 0 : img.getHeight(null);
    }

    /** Pauses the animation at the current frame. */
    public void pause() { paused = true; }

    /** Resumes the animation. */
    public void play() { paused = false; }

    /**
     * Pauses the animation at a specific frame index.
     * @param frame frame index to pause at
     */
    public void pauseAt(int frame) {
        paused = true;
        currentFrame = Math.min(frame, frames.size() - 1);
    }

    /**
     * Sets the animation to a specific frame immediately.
     * @param frame frame index
     */
    public void setAnimationFrame(int frame) {
        currentFrame = Math.min(frame, frames.size() - 1);
    }

    /**
     * Sets the animation playback speed multiplier.
     * @param speed 1.0 = normal, 2.0 = double speed
     */
    public void setAnimationSpeed(float speed) { this.speed = speed; }

    /** Clears all frames and resets timing. */
    public void clear() {
        frames.clear();
        currentFrame = 0;
        animTime = 0;
        totalDuration = 0;
    }

    /** @return true if the animation has no frames */
    public boolean isEmpty() { return frames.isEmpty(); }

    /** @return number of frames */
    public int getFrameCount() { return frames.size(); }
}
