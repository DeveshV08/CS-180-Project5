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
    // The enemy image loaded from disk
    private final BufferedImage image;
    // Rotation (degrees, clockwise) applied about the cell center so the sprite
    // turns to face its direction of travel (0 = upright / facing up).
    private double facing;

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

        // Fit the image inside the cell box while keeping its aspect ratio
        int imgW = image.getWidth();
        int imgH = image.getHeight();
        double scale = Math.min((double) cellW / imgW, (double) cellH / imgH);
        int drawW = (int) Math.round(imgW * scale);
        int drawH = (int) Math.round(imgH * scale);

        // Center the drawn image on the cell center
        int drawX = (int) Math.round(this.x - drawW / 2.0);
        int drawY = (int) Math.round(this.y - drawH / 2.0);

        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING,
                RenderingHints.VALUE_RENDER_QUALITY);

        // Rotate about the cell center so the sprite turns to face its travel
        // direction. Only transform when a non-upright angle is set.
        if (facing != 0.0) {
            java.awt.geom.AffineTransform old = g.getTransform();
            g.rotate(Math.toRadians(facing), this.x, this.y);
            g.drawImage(image, drawX, drawY, drawW, drawH, null);
            g.setTransform(old);
        } else {
            g.drawImage(image, drawX, drawY, drawW, drawH, null);
        }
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
