import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;

/**
 * SpeedBoost class
 * A concrete Sprite that renders the speed-boost power-up as a small blue
 * rocket. It is centered in the maze cell it occupies and scaled relative to
 * the cell size so it fits inside the cell without touching the walls. Like the
 * other power-ups, it is drawn through the shared {@link Sprite} contract.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */
class SpeedBoost implements Sprite {

    // Center position in pixels
    private double x;
    private double y;
    // Pixel size of one maze cell, used to scale the rocket to fit
    private int cellW;
    private int cellH;

    public SpeedBoost() {
        this.cellW = 1;
        this.cellH = 1;
    }

    // Keep the rocket's fit box in sync with the live cell size
    public void setCellSize(int cellW, int cellH) {
        this.cellW = Math.max(1, cellW);
        this.cellH = Math.max(1, cellH);
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        this.x = x;
        this.y = y;

        // Overall drawing size: a bit smaller than the cell so it stays centered
        int size = Math.max(8, (int) (Math.min(cellW, cellH) * 0.7));
        double cx = this.x;
        double cy = this.y;
        double w = size;
        double h = size;
        double left = cx - w / 2.0;
        double top = cy - h / 2.0;

        double bodyW = w * 0.34;          // fuselage width
        double bodyX = cx - bodyW / 2.0;  // fuselage left edge
        double noseTop = top + h * 0.04;  // tip of the nose cone
        double bodyTop = top + h * 0.28;  // top of the cylindrical body
        double bodyBot = top + h * 0.78;  // bottom of the cylindrical body

        // Flame (drawn first so it sits behind the body)
        GeneralPath flame = new GeneralPath();
        flame.moveTo(cx - bodyW * 0.30, bodyBot);
        flame.lineTo(cx, top + h * 0.98);
        flame.lineTo(cx + bodyW * 0.30, bodyBot);
        flame.closePath();
        g.setColor(new Color(255, 150, 40));
        g.fill(flame);
        GeneralPath flameInner = new GeneralPath();
        flameInner.moveTo(cx - bodyW * 0.15, bodyBot);
        flameInner.lineTo(cx, top + h * 0.90);
        flameInner.lineTo(cx + bodyW * 0.15, bodyBot);
        flameInner.closePath();
        g.setColor(new Color(255, 220, 120));
        g.fill(flameInner);

        // Fins (blue), left and right of the lower body
        g.setColor(new Color(20, 80, 200));
        GeneralPath finL = new GeneralPath();
        finL.moveTo(bodyX, bodyBot - h * 0.18);
        finL.lineTo(left + w * 0.04, bodyBot + h * 0.02);
        finL.lineTo(bodyX, bodyBot);
        finL.closePath();
        g.fill(finL);
        GeneralPath finR = new GeneralPath();
        finR.moveTo(bodyX + bodyW, bodyBot - h * 0.18);
        finR.lineTo(left + w - w * 0.04, bodyBot + h * 0.02);
        finR.lineTo(bodyX + bodyW, bodyBot);
        finR.closePath();
        g.fill(finR);

        // Nose cone (darker blue triangle)
        GeneralPath nose = new GeneralPath();
        nose.moveTo(cx, noseTop);
        nose.lineTo(bodyX, bodyTop);
        nose.lineTo(bodyX + bodyW, bodyTop);
        nose.closePath();
        g.setColor(new Color(15, 60, 170));
        g.fill(nose);

        // Cylindrical body (blue)
        g.setColor(new Color(40, 110, 230));
        g.fillRect((int) bodyX, (int) bodyTop, (int) Math.round(bodyW),
                (int) Math.round(bodyBot - bodyTop));

        // Outline the body for definition
        g.setColor(new Color(10, 40, 120));
        g.drawRect((int) bodyX, (int) bodyTop, (int) Math.round(bodyW),
                (int) Math.round(bodyBot - bodyTop));

        // Window (light cyan circle)
        double winR = bodyW * 0.26;
        double winCy = bodyTop + (bodyBot - bodyTop) * 0.35;
        g.setColor(new Color(200, 240, 255));
        g.fill(new Ellipse2D.Double(cx - winR, winCy - winR, winR * 2, winR * 2));
        g.setColor(new Color(10, 40, 120));
        g.draw(new Ellipse2D.Double(cx - winR, winCy - winR, winR * 2, winR * 2));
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
