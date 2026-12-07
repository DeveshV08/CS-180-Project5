import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

/**
 * FreezePower class
 * A concrete Sprite that renders the freeze power-up as a light-blue snowflake.
 * When collected it stuns all enemies in place for a few seconds, during which
 * time none of them can move or catch the player. It is centered in the maze
 * cell it occupies and scaled relative to the cell size so it fits inside the
 * cell without touching the walls. Like the other power-ups, it is drawn through
 * the shared {@link Sprite} contract.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */
class FreezePower implements Sprite {

    // Center position in pixels
    private double x;
    private double y;
    // Pixel size of one maze cell, used to scale the snowflake to fit
    private int cellW;
    private int cellH;

    public FreezePower() {
        this.cellW = 1;
        this.cellH = 1;
    }

    // Keep the snowflake's fit box in sync with the live cell size
    public void setCellSize(int cellW, int cellH) {
        this.cellW = Math.max(1, cellW);
        this.cellH = Math.max(1, cellH);
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        this.x = x;
        this.y = y;

        // Overall drawing size: a bit smaller than the cell so it stays centered
        int size = Math.max(8, (int) (Math.min(cellW, cellH) * 0.72));
        double cx = this.x;
        double cy = this.y;
        double r = size / 2.0;
        double arm = r * 0.92;       // length of each snowflake arm
        double tick = r * 0.32;      // length of the small side-branches

        // Soft glow disc behind the flakes for a "frosty" look
        g.setColor(new Color(180, 225, 255, 70));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));

        g.setColor(new Color(120, 210, 255));
        g.setStroke(new BasicStroke(Math.max(2f, size * 0.09f),
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        // Six arms spaced 60 degrees apart, each with two little side branches
        for (int i = 0; i < 6; i++) {
            double ang = Math.toRadians(i * 60);
            double ex = cx + Math.cos(ang) * arm;
            double ey = cy + Math.sin(ang) * arm;
            g.draw(new Line2D.Double(cx, cy, ex, ey));

            // Branch point partway out along the arm
            double bx = cx + Math.cos(ang) * (arm * 0.6);
            double by = cy + Math.sin(ang) * (arm * 0.6);
            for (int s = -1; s <= 1; s += 2) {
                double bang = ang + Math.toRadians(s * 55);
                g.draw(new Line2D.Double(bx, by,
                        bx + Math.cos(bang) * tick,
                        by + Math.sin(bang) * tick));
            }
            // Small tip prongs
            for (int s = -1; s <= 1; s += 2) {
                double tang = ang + Math.toRadians(s * 40);
                g.draw(new Line2D.Double(ex, ey,
                        ex - Math.cos(tang) * (tick * 0.8),
                        ey - Math.sin(tang) * (tick * 0.8)));
            }
        }

        // Bright center dot
        g.setColor(new Color(225, 245, 255));
        double cr = Math.max(1.5, size * 0.08);
        g.fill(new Ellipse2D.Double(cx - cr, cy - cr, cr * 2, cr * 2));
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
