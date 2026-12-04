import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;

/**
 * Character class
 * A concrete Sprite that renders the player character (a simple stylized head)
 * at a pixel center within the maze. Implements the Sprite contract so the
 * GamePanel can draw it through the shared interface.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */
class Character implements Sprite {

    // Center position in pixels
    private double x;
    private double y;
    // Radius used for rendering, scaled to the maze cell size
    private int radius;

    public Character(double x, double y, int radius) {
        this.x = x;
        this.y = y;
        this.radius = Math.max(2, radius);
    }

    // Allow the panel to keep the character positioned/sized relative to the maze
    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public void setRadius(int radius) {
        this.radius = Math.max(2, radius);
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        this.x = x;
        this.y = y;

        int px = (int) this.x;
        int py = (int) this.y;
        int d = this.radius * 2;

        // Body / head
        g.setColor(new Color(245, 197, 66)); // warm yellow
        g.setStroke(new BasicStroke(2f));
        g.fillOval(px - this.radius, py - this.radius, d, d);
        g.setColor(new Color(120, 90, 10));
        g.drawOval(px - this.radius, py - this.radius, d, d);

        // Eyes
        int eyeR = Math.max(1, this.radius / 4);
        int eyeOffsetX = Math.max(1, this.radius / 2);
        int eyeOffsetY = Math.max(1, this.radius / 4);
        g.setColor(Color.DARK_GRAY);
        g.fillOval(px - eyeOffsetX - eyeR, py - eyeOffsetY - eyeR, eyeR * 2, eyeR * 2);
        g.fillOval(px + eyeOffsetX - eyeR, py - eyeOffsetY - eyeR, eyeR * 2, eyeR * 2);

        // Beak / mouth
        g.setColor(new Color(230, 120, 30));
        int beakW = Math.max(2, this.radius / 2);
        int beakH = Math.max(2, this.radius / 3);
        g.fillOval(px - beakW / 2, py + eyeOffsetY, beakW, beakH);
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
