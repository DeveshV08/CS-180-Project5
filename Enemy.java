import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;

/**
 * Enemy class
 * A concrete Sprite that renders an enemy (the first one uses Freddy.jpg).
 * The image is drawn aspect-fit (keeping its proportions) and centered inside
 * the enemy's current maze cell. Like {@link Character}, it is drawn through the
 * shared {@link Sprite} contract.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */
class Enemy implements Sprite {

    // Center position in pixels
    private double x;
    private double y;
    // Pixel size of one maze cell, used to aspect-fit the image inside it
    private int cellW;
    private int cellH;
    // The enemy image loaded from disk (kept at full resolution only as the
    // source for a one-time downscale; it is never scaled directly per frame).
    private final BufferedImage image;
    // Rotation (degrees, clockwise) applied about the cell center so the sprite
    // turns to face its direction of travel (0 = upright / facing up).
    private double facing;
    // Cached cell-sized, aspect-fit bitmap built ONCE per cell size and blitted
    // 1:1 on every repaint. Caching avoids re-scaling the huge source image
    // (e.g. a 4096x4096 PNG) ~15x/second, which caused heap exhaustion.
    private BufferedImage fit;
    // The cell size the cached fit bitmap was built for (invalidates the cache
    // when the live cell dimensions change).
    private int fitCellW = -1;
    private int fitCellH = -1;

    // Set the facing angle in degrees; 0 keeps the image upright (facing up).
    public void setFacing(double degrees) {
        this.facing = degrees;
    }

    public Enemy(String filename) {
        BufferedImage loaded = null;
        try {
            loaded = ImageIO.read(new File(filename));
        } catch (IOException e) {
            e.printStackTrace();
        }
        this.image = loaded;
    }

    // Let the panel keep the fit box in sync with the live cell size
    public void setCellSize(int cellW, int cellH) {
        this.cellW = Math.max(1, cellW);
        this.cellH = Math.max(1, cellH);
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        this.x = x;
        this.y = y;

        if (image == null) {
            // Fallback marker if the image could not be loaded
            g.setColor(java.awt.Color.RED);
            int s = Math.max(4, Math.min(cellW, cellH) / 2);
            g.fillRect((int) this.x - s / 2, (int) this.y - s / 2, s, s);
            return;
        }

        // Ensure the cached cell-sized bitmap exists for the current cell size.
        // This downscale happens once per (re)size, NOT once per repaint, so the
        // huge source image is never scaled on the render loop.
        ensureFit();

        // Center the cached bitmap on the cell center and blit it 1:1 (or rotated).
        int drawW = fit.getWidth();
        int drawH = fit.getHeight();
        int drawX = (int) Math.round(this.x - drawW / 2.0);
        int drawY = (int) Math.round(this.y - drawH / 2.0);

        if (facing != 0.0) {
            java.awt.geom.AffineTransform old = g.getTransform();
            g.rotate(Math.toRadians(facing), this.x, this.y);
            g.drawImage(fit, drawX, drawY, null);
            g.setTransform(old);
        } else {
            g.drawImage(fit, drawX, drawY, null);
        }
    }

    /*
     * Builds (or rebuilds) the cached cell-sized, aspect-fit bitmap. It performs
     * the single expensive scale from the full-resolution source here, then the
     * result is blitted cheaply on every draw() until the cell size changes.
     */
    private void ensureFit() {
        if (fit != null && fitCellW == cellW && fitCellH == cellH) {
            return; // cache is valid for the current cell size
        }

        int imgW = image.getWidth();
        int imgH = image.getHeight();
        double scale = Math.min((double) cellW / imgW, (double) cellH / imgH);
        int fitW = Math.max(1, (int) Math.round(imgW * scale));
        int fitH = Math.max(1, (int) Math.round(imgH * scale));

        BufferedImage scaled = new BufferedImage(fitW, fitH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D sg = scaled.createGraphics();
        sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        sg.setRenderingHint(RenderingHints.KEY_RENDERING,
                RenderingHints.VALUE_RENDER_QUALITY);
        sg.drawImage(image, 0, 0, fitW, fitH, null);
        sg.dispose();

        this.fit = scaled;
        this.fitCellW = cellW;
        this.fitCellH = cellH;
    }

    @Override
    public double getX() {
        return this.x;
    }

    @Override
    public double getY() {
        return this.y;
    }
}
