import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Character class
 * A concrete Sprite that renders the player as a top-down teenager walking
 * through the maze. The figure is drawn from above so it reads correctly at any
 * rotation: it turns to face its direction of travel (via {@link #setFacing})
 * and its legs swing in a short walk cycle every time {@link #startWalk} is
 * called (the panel triggers this on each successful step). When the player is
 * standing still, the legs settle back together.
 *
 * <p>Local (unrotated) space is authored with the character facing "up" toward
 * negative Y, the same convention used by the original sprite and the enemies.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */
class Character implements Sprite {

    // Center position in pixels
    private double x;
    private double y;
    // Overall size, scaled to the maze cell size
    private int radius;
    // Rotation (degrees, clockwise) applied about the center so the character
    // turns to face its direction of travel (0 = upright / facing up).
    private double facing;

    // How long (nanoseconds) one step's walk cycle plays before the legs settle.
    private static final long WALK_DURATION_NS = 450_000_000L;
    // How many full leg-swing cycles happen over one step's animation.
    private static final double WALK_CYCLES = 2.0;
    // Wall-clock instant (System.nanoTime) the current step's walk began;
    // Long.MIN_VALUE means "not walking".
    private long walkStartNs = Long.MIN_VALUE;

    // Palette for the teenager sprite.
    private static final Color HOODIE = new Color(58, 124, 165);
    private static final Color HOODIE_EDGE = new Color(33, 78, 108);
    private static final Color SKIN = new Color(241, 204, 170);
    private static final Color SKIN_EDGE = new Color(176, 134, 100);
    private static final Color HAIR = new Color(72, 46, 27);
    private static final Color JEANS = new Color(62, 66, 96);
    private static final Color SHOE = new Color(238, 238, 238);
    private static final Color SHOE_EDGE = new Color(120, 120, 120);

    // Set the facing angle in degrees; 0 keeps the character facing up.
    public void setFacing(double degrees) {
        this.facing = degrees;
    }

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

    /*
     * Begin a fresh walk cycle. Called by the panel whenever the player actually
     * takes a step, so the legs animate for the duration of a step and then rest.
     */
    public void startWalk() {
        this.walkStartNs = System.nanoTime();
    }

    // True while a step's walk cycle is still playing.
    public boolean isWalking() {
        return walkStartNs != Long.MIN_VALUE
                && (System.nanoTime() - walkStartNs) < WALK_DURATION_NS;
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        this.x = x;
        this.y = y;

        double r = this.radius;

        // Leg swing, driven purely by how far into the step's animation we are, so
        // the cycle length is independent of the redraw frame rate. When not
        // walking the swing is exactly 0 and the legs stand together.
        double swing = 0.0;
        if (walkStartNs != Long.MIN_VALUE) {
            double t = (System.nanoTime() - walkStartNs) / (double) WALK_DURATION_NS;
            if (t >= 0.0 && t <= 1.0) {
                swing = Math.sin(t * Math.PI * 2.0 * WALK_CYCLES);
            }
        }

        // Translate to the sprite center, then rotate so the teenager turns to face
        // its direction of travel; all geometry below is authored in local space.
        AffineTransform old = g.getTransform();
        AffineTransform at = new AffineTransform(old);
        at.translate(this.x, this.y);
        if (facing != 0.0) {
            at.rotate(Math.toRadians(facing));
        }
        // Center the figure (its geometry sits mostly below the origin) on the pivot.
        at.translate(0, -r * 0.35);
        g.setTransform(at);

        try {
            g.setStroke(new BasicStroke(Math.max(1f, (float) (r * 0.06))));

            // --- Legs (drawn first so the torso overlaps their tops) ------------
            double legLen = r * 0.95;
            double legW = r * 0.42;
            double hipY = r * 0.45;
            double stride = r * 0.30; // how far a foot swings forward/back
            drawLeg(g, -legW * 0.62, hipY, legW, legLen, swing * stride);
            drawLeg(g, legW * 0.62 - legW, hipY, legW, legLen, -swing * stride);

            // --- Arms (beside the torso) -----------------------------------------
            double armW = r * 0.34;
            double armLen = r * 0.85;
            double armSwing = r * 0.12;
            g.setColor(HOODIE_EDGE);
            g.fill(new RoundRectangle2D.Double(
                    -r * 0.86 - armW / 2.0, r * 0.05 - swing * armSwing,
                    armW, armLen, armW, armW));
            g.fill(new RoundRectangle2D.Double(
                    r * 0.86 - armW / 2.0, r * 0.05 + swing * armSwing,
                    armW, armLen, armW, armW));

            // --- Torso / hoodie --------------------------------------------------
            double torsoW = r * 1.5;
            double torsoH = r * 1.3;
            Ellipse2D torso = new Ellipse2D.Double(
                    -torsoW / 2.0, -r * 0.15, torsoW, torsoH);
            g.setColor(HOODIE);
            g.fill(torso);
            g.setColor(HOODIE_EDGE);
            g.draw(torso);

            // Hood behind the head (a little bump toward the back = positive Y).
            Ellipse2D hood = new Ellipse2D.Double(
                    -r * 0.5, r * 0.15, r * 1.0, r * 0.7);
            g.setColor(HOODIE_EDGE);
            g.fill(hood);

            // --- Head with a hair fringe toward the front (-Y) -------------------
            double headR = r * 0.58;
            double headCY = -r * 0.45;
            // Hair (slightly larger and shifted toward the front) peeks out as a
            // fringe above the face.
            Ellipse2D hair = new Ellipse2D.Double(
                    -headR, headCY - headR - r * 0.05, headR * 2, headR * 2);
            g.setColor(HAIR);
            g.fill(hair);
            // Face.
            Ellipse2D head = new Ellipse2D.Double(
                    -headR * 0.92, headCY - headR * 0.92, headR * 1.84, headR * 1.84);
            g.setColor(SKIN);
            g.fill(head);
            g.setColor(SKIN_EDGE);
            g.draw(head);
        } finally {
            g.setTransform(old);
        }
    }

    /*
     * Draws one leg: a jeans thigh/shin rounded rectangle plus a sneaker at its
     * far (back) end, with the whole leg shifted by the walk stride (positive =
     * swung forward toward -Y, negative = back).
     */
    private void drawLeg(Graphics2D g, double topX, double hipY,
            double legW, double legLen, double stride) {
        double y = hipY - stride; // swinging a leg forward reduces its Y extent
        RoundRectangle2D leg = new RoundRectangle2D.Double(
                topX, y, legW, legLen + Math.abs(stride) * 0.2, legW, legW);
        g.setColor(JEANS);
        g.fill(leg);

        // Sneaker at the lower (back) end of the leg.
        double shoeH = legW * 0.7;
        RoundRectangle2D shoe = new RoundRectangle2D.Double(
                topX - legW * 0.08, y + legLen - shoeH * 0.3,
                legW * 1.16, shoeH, shoeH, shoeH);
        g.setColor(SHOE);
        g.fill(shoe);
        g.setColor(SHOE_EDGE);
        g.draw(shoe);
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
