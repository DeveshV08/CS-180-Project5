import java.awt.*;
import java.util.ArrayList;
import javax.swing.*;

/**
 * GamePanel class
 * A JPanel that renders the maze and the player character.
 *
 * The panel owns the {@link Maze} layout and a {@link Character} sprite. On
 * every repaint it draws all remaining maze walls and then asks the character
 * (a {@link Sprite}) to draw itself at the center of its current cell. The
 * character's pixel position is recomputed from the panel size so the maze and
 * player always scale to fit the window.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */
class GamePanel extends JPanel {

    // The maze layout to render
    private final Maze maze;
    // The player character sprite
    private final Character character;
    // Sprites drawn through the generic Sprite interface (kept for extensibility)
    private final ArrayList<Sprite> sprites;

    // Padding (in pixels) kept around the maze inside the panel
    private static final int MARGIN = 20;
    // Thickness of the maze wall lines
    private static final int WALL_STROKE = 3;

    // Cell where the character starts (top-left corner)
    private int charRow = 0;
    private int charCol = 0;

    public GamePanel(Color color, Maze maze) {
        this.maze = maze;
        this.sprites = new ArrayList<>();
        this.character = new Character(0, 0, 8);
        this.sprites.add(this.character);

        setFocusable(true);
        setBackground(color);

        // Redraw on a fixed interval so the render loop is live
        new Timer(64, e -> repaint()).start();
    }

    // Method to add sprites to the game panel
    public void addSprite(Sprite s) {
        this.sprites.add(s);
    }

    // Compute the pixel size of a single maze cell for the current panel size
    private int cellWidth() {
        int usable = getWidth() - 2 * MARGIN;
        return Math.max(1, usable / maze.getCols());
    }

    private int cellHeight() {
        int usable = getHeight() - 2 * MARGIN;
        return Math.max(1, usable / maze.getRows());
    }

    @Override
    protected void paintComponent(Graphics g) {
        // This super call is required! (also paints the background color)
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        int cw = cellWidth();
        int ch = cellHeight();

        drawMaze(g2, cw, ch);

        // Position the character at the center of its current cell, then draw
        double cx = MARGIN + charCol * cw + cw / 2.0;
        double cy = MARGIN + charRow * ch + ch / 2.0;
        int radius = (int) (Math.min(cw, ch) * 0.32);
        character.setRadius(radius);
        character.draw(g2, cx, cy, getWidth(), getHeight());
    }

    // Draw every wall that is still present in the maze grid
    private void drawMaze(Graphics2D g2, int cw, int ch) {
        g2.setColor(new Color(20, 20, 20));
        g2.setStroke(new BasicStroke(WALL_STROKE));

        int rows = maze.getRows();
        int cols = maze.getCols();

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int x = MARGIN + c * cw;
                int y = MARGIN + r * ch;

                if (maze.hasWall(r, c, Maze.wallN())) {
                    g2.drawLine(x, y, x + cw, y);
                }
                if (maze.hasWall(r, c, Maze.wallW())) {
                    g2.drawLine(x, y, x, y + ch);
                }
                // Draw the outer East/South boundaries (cells on the edges)
                if (c == cols - 1 && maze.hasWall(r, c, Maze.wallE())) {
                    g2.drawLine(x + cw, y, x + cw, y + ch);
                }
                if (r == rows - 1 && maze.hasWall(r, c, Maze.wallS())) {
                    g2.drawLine(x, y + ch, x + cw, y + ch);
                }
            }
        }
    }
}
