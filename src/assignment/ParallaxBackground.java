package assignment;

import java.awt.*;
import javax.swing.ImageIcon;

/**
 * ParallaxBackground - renders multiple background layers that scroll at
 * different speeds relative to the camera, creating an illusion of depth.
 *
 * Each layer has a scroll factor: 0.0 = stationary, 1.0 = moves with world.
 * Values between give parallax depth. The sky gradient is always drawn first.
 *
 * @author Assignment
 */
public class ParallaxBackground {

    /** A single scrolling background layer. */
    private static class Layer {
        Image  image;
        float  scrollFactor; // how much this layer moves per world pixel
        float  yPos;         // fixed screen y position

        Layer(Image image, float scrollFactor, float yPos) {
            this.image        = image;
            this.scrollFactor = scrollFactor;
            this.yPos         = yPos;
        }
    }

    /** All registered background layers, drawn back-to-front. */
    private final java.util.ArrayList<Layer> layers = new java.util.ArrayList<>();

    /** Screen dimensions for tiling. */
    private int screenW, screenH;

    /**
     * Constructs the parallax background for the given screen size.
     *
     * @param screenW Screen width in pixels.
     * @param screenH Screen height in pixels.
     */
    public ParallaxBackground(int screenW, int screenH) {
        this.screenW = screenW;
        this.screenH = screenH;
    }

    /**
     * Adds a scrolling image layer.
     *
     * @param imagePath    Path to the layer image.
     * @param scrollFactor Parallax factor (0 = static, 0.5 = half speed).
     * @param yPos         Vertical screen position for this layer.
     */
    public void addLayer(String imagePath, float scrollFactor, float yPos) {
        Image img = new ImageIcon(imagePath).getImage();
        layers.add(new Layer(img, scrollFactor, yPos));
    }

    /**
     * Draws all background layers. The sky gradient is drawn first, then
     * each layer is tiled horizontally and shifted by the parallax offset.
     *
     * @param g       Graphics context.
     * @param xOffset Current camera x offset (world pixels scrolled).
     */
    public void draw(Graphics2D g, int xOffset) {
        // Sky gradient
        drawSkyGradient(g);

        // Each layer
        for (Layer layer : layers) {
            if (layer.image == null) continue;

            int imgW = layer.image.getWidth(null);
            int imgH = layer.image.getHeight(null);
            if (imgW <= 0 || imgH <= 0) continue;

            // Parallax offset
            int offset = (int)(xOffset * layer.scrollFactor) % imgW;
            if (offset < 0) offset += imgW;

            // Tile the image across the screen width
            int startX = -offset;
            while (startX < screenW) {
                g.drawImage(layer.image, startX, (int)layer.yPos, imgW, imgH, null);
                startX += imgW;
            }
        }
    }

    /**
     * Draws a soft sky gradient from light blue at the top to a lighter
     * horizon colour at the bottom.
     *
     * @param g Graphics context.
     */
    private void drawSkyGradient(Graphics2D g) {
        // Save state
        Paint oldPaint = g.getPaint();
        Color oldColor = g.getColor();

        GradientPaint sky = new GradientPaint(
                0, 0,       new Color(135, 206, 235),
                0, screenH, new Color(200, 230, 255)
        );
        g.setPaint(sky);
        g.fillRect(0, 0, screenW, screenH);

        // Fully restore state
        g.setPaint(null);
        g.setColor(oldColor);
    }
}