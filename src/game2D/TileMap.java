package game2D;

import javax.swing.ImageIcon;
import java.awt.*;
import java.io.*;
import java.util.HashMap;

/**
 * TileMap - loads and renders a tile-based game world from a text file.
 *
 * File format:
 *   width height tileW tileH
 *   // comments
 *   #char=image.png   (tile mappings)
 *   #map
 *   (tile rows using the characters defined above, '.' = empty)
 *
 * @author Assignment
 */
public class TileMap {

    /** 2D array of tiles indexed [row][col]. Null means empty. */
    private Tile[][] tiles;

    /** Width of the map in tiles. */
    private int mapWidth;
    /** Height of the map in tiles. */
    private int mapHeight;
    /** Width of each tile in pixels. */
    private int tileW;
    /** Height of each tile in pixels. */
    private int tileH;

    /** The directory where tile images are located. */
    private String resourcePath;

    /**
     * Constructs a TileMap by loading from the given file.
     *
     * @param filename     Path to the map text file.
     * @param resourcePath Directory containing tile images.
     */
    public TileMap(String filename, String resourcePath) {
        this.resourcePath = resourcePath;
        load(filename);
    }

    /**
     * Loads and parses the tile map from the given text file.
     *
     * @param filename Path to the map file.
     */
    private void load(String filename) {
        HashMap<Character, Image> imageMap = new HashMap<>();
        try (BufferedReader br = new BufferedReader(new FileReader(filename))) {
            String line = br.readLine();
            if (line == null) return;

            // First line: width height tileW tileH
            String[] dims = line.trim().split("\\s+");
            mapWidth = Integer.parseInt(dims[0]);
            mapHeight = Integer.parseInt(dims[1]);
            tileW = Integer.parseInt(dims[2]);
            tileH = Integer.parseInt(dims[3]);
            tiles = new Tile[mapHeight][mapWidth];

            boolean readingMap = false;
            int row = 0;

            while ((line = br.readLine()) != null) {
                // Skip comments
                if (line.startsWith("//")) continue;

                if (line.startsWith("#map")) {
                    readingMap = true;
                    continue;
                }

                // Tile image mappings: #char=filename
                if (line.startsWith("#") && line.contains("=")) {
                    char key = line.charAt(1);
                    String imgFile = resourcePath + "/" + line.substring(line.indexOf('=') + 1).trim();
                    Image img = new ImageIcon(imgFile).getImage();
                    imageMap.put(key, img);
                    continue;
                }

                // Map data rows
                if (readingMap && row < mapHeight) {
                    for (int col = 0; col < line.length() && col < mapWidth; col++) {
                        char c = line.charAt(col);
                        if (c != '.' && imageMap.containsKey(c)) {
                            tiles[row][col] = new Tile(imageMap.get(c), true);
                        }
                    }
                    row++;
                }
            }
        } catch (IOException e) {
            System.err.println("Error loading map: " + filename + " - " + e.getMessage());
        }
    }

    /**
     * Renders the visible portion of the tile map to the screen.
     *
     * @param g       Graphics context.
     * @param xOffset Horizontal camera offset.
     * @param yOffset Vertical camera offset.
     * @param screenW Screen width (for culling tiles outside view).
     * @param screenH Screen height.
     */
    public void draw(Graphics2D g, int xOffset, int yOffset, int screenW, int screenH) {
        // Calculate the range of visible tiles
        int startCol = Math.max(0, xOffset / tileW);
        int endCol   = Math.min(mapWidth,  (xOffset + screenW) / tileW + 1);
        int startRow = Math.max(0, yOffset / tileH);
        int endRow   = Math.min(mapHeight, (yOffset + screenH) / tileH + 1);

        for (int r = startRow; r < endRow; r++) {
            for (int c = startCol; c < endCol; c++) {
                Tile t = tiles[r][c];
                if (t != null) {
                    int sx = c * tileW - xOffset;
                    int sy = r * tileH - yOffset;
                    g.drawImage(t.getImage(), sx, sy, tileW, tileH, null);
                }
            }
        }
    }

    /**
     * Returns the tile at the given world-pixel position, or null if empty.
     *
     * @param worldX World x coordinate in pixels.
     * @param worldY World y coordinate in pixels.
     * @return The Tile at that position, or null.
     */
    public Tile getTileAt(float worldX, float worldY) {
        int col = (int)(worldX / tileW);
        int row = (int)(worldY / tileH);
        if (row < 0 || row >= mapHeight || col < 0 || col >= mapWidth) return null;
        return tiles[row][col];
    }

    /**
     * Checks whether the given world-pixel point overlaps a solid tile.
     *
     * @param worldX World x in pixels.
     * @param worldY World y in pixels.
     * @return true if the point is inside a solid tile.
     */
    public boolean isSolid(float worldX, float worldY) {
        Tile t = getTileAt(worldX, worldY);
        return t != null && t.isSolid();
    }

    /**
     * Returns the total pixel width of the map.
     *
     * @return Map width in pixels.
     */
    public int getPixelWidth()  { return mapWidth  * tileW; }

    /**
     * Returns the total pixel height of the map.
     *
     * @return Map height in pixels.
     */
    public int getPixelHeight() { return mapHeight * tileH; }

    /** @return tile width in pixels */
    public int getTileWidth()  { return tileW; }
    /** @return tile height in pixels */
    public int getTileHeight() { return tileH; }
    /** @return map width in tiles */
    public int getMapWidth()   { return mapWidth; }
    /** @return map height in tiles */
    public int getMapHeight()  { return mapHeight; }
}
