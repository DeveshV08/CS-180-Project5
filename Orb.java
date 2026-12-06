import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;

/**
 * Orb class
 * A concrete Sprite that renders a collectible yellow orb. It is centered in the
 * maze cell it occupies and scaled relative to the cell size so it fits inside
 * the cell without touching the walls. Like {@link Character} and {@link Enemy},
 * it is drawn through the shared {@link Sprite} contract.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */
class Orb implements Sprite {

    // Center position in pixels
    private double x;
    private double y;
    // Pixel size of one maze cell, used to scale the orb to fit
    private int cellW;
    private int cellH;

    public Orb() {
        this.cellW = 1;
        this.cellH = 1;
    }

    // Let the panel keep the orb's fit box in sync with the live cell size
    public void setCellSize(int cellW, int cellH) {
        this.cellW = Math.max(1, cellW);
        this.cellH = Math.max(1, cellH);
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        this.x = x;
        this.y = y;

        // Diameter a bit smaller than the cell so it stays centered and clear of walls
        int diameter = Math.max(4, (int) (Math.min(cellW, cellH) * 0.45));
        double px = this.x - diameter / 2.0;
        double py = this.y - diameter / 2.0;
        Ellipse2D circle = new Ellipse2D.Double(px, py, diameter, diameter);

        // Soft glow using a radial gradient (bright center -> golden edge)
        RadialGradientPaint paint = new RadialGradientPaint(
                new Point((int) this.x, (int) this.y),
                diameter / 2.0f,
                new float[] { 0.0f, 1.0f },
                new Color[] { new Color(255, 255, 170), new Color(240, 200, 0) });
        g.setPaint(paint);
        g.fill(circle);

        // Outline + small specular highlight
        g.setColor(new Color(180, 140, 0));
        g.setStroke(new BasicStroke(2f));
        g.draw(circle);
        g.setColor(new Color(255, 255, 220));
        int hl = Math.max(2, diameter / 4);
        g.fillOval((int) this.x - diameter / 3, (int) this.y - diameter / 3, hl, hl);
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
