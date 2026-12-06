import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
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
class GamePanel extends JPanel implements KeyListener {

    // The maze layout to render
    private final Maze maze;
    // The player character sprite
    private final Character character;
    // The enemy sprite (draws Freddy.jpg, chases the player)
    private final Enemy enemy;
    // Sprites drawn through the generic Sprite interface (kept for extensibility)
    private final ArrayList<Sprite> sprites;

    // Padding (in pixels) kept around the maze inside the panel
    private static final int MARGIN = 20;
    // Thickness of the maze wall lines
    private static final int WALL_STROKE = 3;

    // Image used for the first enemy
    private static final String ENEMY_IMAGE = "Freddy.jpg";
    // How often (milliseconds) the enemy takes one autonomous step
    private static final int ENEMY_MOVE_MS = 250;

    // Cell where the character starts (top-left corner)
    private static final int PLAYER_START_ROW = 0;
    private static final int PLAYER_START_COL = 0;
    private int charRow = PLAYER_START_ROW;
    private int charCol = PLAYER_START_COL;

    // Current cell of the enemy
    private int enemyRow = 0;
    private int enemyCol = 0;

    // Total orbs to scatter through the maze
    private static final int ORB_COUNT = 100;
    // Orbs still left to collect (starts at ORB_COUNT, counts down to 0)
    private int orbsRemaining = ORB_COUNT;
    // Parallel arrays: orb i lives at (orbRow[i], orbCol[i]) and is shown while
    // orbAlive[i] is true. One shared sprite instance renders each orb.
    private final int[] orbRow = new int[ORB_COUNT];
    private final int[] orbCol = new int[ORB_COUNT];
    private final boolean[] orbAlive = new boolean[ORB_COUNT];
    private final Orb orbSprite = new Orb();
    private final java.util.Random rng = new java.util.Random(20260410L);

    public GamePanel(Color color, Maze maze) {
        this.maze = maze;
        this.sprites = new ArrayList<>();
        this.character = new Character(0, 0, 8);
        this.sprites.add(this.character);
        this.enemy = new Enemy(ENEMY_IMAGE);
        this.sprites.add(this.enemy);

        // Enemy always spawns at the cell furthest from the player
        spawnEnemy();

        // Scatter the collectible orbs across the maze
        spawnOrbs();

        setFocusable(true);
        setBackground(color);

        // Handle keyboard input: arrow keys and WASD move the player one cell
        addKeyListener(this);

        // The enemy moves on its own, one cell every 250 ms, independent of input
        new Timer(ENEMY_MOVE_MS, e -> {
            stepEnemy();
            repaint();
        }).start();

        // Redraw on a fixed interval so the render loop is live
        new Timer(64, e -> repaint()).start();
    }

    /*
     * Places the enemy at the maze cell that is furthest (shortest-path) from the
     * player's current position, so it always spawns on the opposite end.
     */
    private void spawnEnemy() {
        int[] far = maze.furthestCellFrom(charRow, charCol);
        this.enemyRow = far[0];
        this.enemyCol = far[1];
    }

    // Reset positions to signal "game over" for now
    private void resetPositions() {
        charRow = PLAYER_START_ROW;
        charCol = PLAYER_START_COL;
        spawnEnemy();
    }

    /*
     * Places ORB_COUNT orbs in randomly chosen, distinct maze cells. Cells are
     * the in-bounds grid squares themselves (walls live on the edges between
     * cells, never in a cell), so any valid (row, col) is guaranteed to be inside
     * the maze and not inside a wall. Orbs are also kept off the player's start
     * cell so the player does not instantly collect one.
     */
    private void spawnOrbs() {
        int rows = maze.getRows();
        int cols = maze.getCols();
        // Build a list of all valid cells, shuffle, and take the first ORB_COUNT
        // to guarantee uniqueness without risking an infinite rejection loop.
        java.util.List<int[]> cells = new java.util.ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (r == PLAYER_START_ROW && c == PLAYER_START_COL) {
                    continue; // keep orbs off the player's spawn cell
                }
                cells.add(new int[] { r, c });
            }
        }
        java.util.Collections.shuffle(cells, rng);
        int n = Math.min(ORB_COUNT, cells.size());
        for (int i = 0; i < ORB_COUNT; i++) {
            if (i < n) {
                orbRow[i] = cells.get(i)[0];
                orbCol[i] = cells.get(i)[1];
                orbAlive[i] = true;
            } else {
                orbAlive[i] = false; // maze too small to fit all orbs
            }
        }
        this.orbsRemaining = n;
    }

    // ---- Keyboard input (KeyListener) -------------------------------------

    /*
     * Moves the character one cell in the requested direction, but only if
     * there is no wall blocking that edge. A single cell step per key press.
     */
    private void movePlayer(int dr, int dc, int wallBit) {
        if (maze.hasWall(charRow, charCol, wallBit)) {
            return; // wall blocks this direction
        }
        charRow += dr;
        charCol += dc;
        // Only the player picks up orbs (the enemy does not)
        collectOrbs();
        // The player may step onto the enemy's cell (the enemy moves on its own
        // timer), so check contact here too.
        checkContact();
        repaint();
    }

    /*
     * If the player is standing on an alive orb, remove it and decrement the
     * remaining counter. Does nothing once all orbs are collected (0).
     */
    private void collectOrbs() {
        if (orbsRemaining <= 0) {
            return; // all collected; do nothing
        }
        for (int i = 0; i < ORB_COUNT; i++) {
            if (orbAlive[i] && orbRow[i] == charRow && orbCol[i] == charCol) {
                orbAlive[i] = false;
                orbsRemaining--;
                break; // only one orb per cell, so one pickup per step
            }
        }
    }

    // End the game (reset positions) if the enemy and player share a cell
    private void checkContact() {
        if (enemyRow == charRow && enemyCol == charCol) {
            resetPositions();
        }
    }

    /*
     * Moves the enemy one cell toward the player (same speed: one cell per the
     * player's step) and then checks for contact. If the enemy lands on the
     * player's cell (or they swap cells), the game ends and, for now, both
     * positions are reset to their spawn locations.
     */
    private void stepEnemy() {
        int oldER = enemyRow;
        int oldEC = enemyCol;

        // Move one step along a shortest path to the player's current cell
        int[] next = maze.nextStepToward(enemyRow, enemyCol, charRow, charCol);
        enemyRow = next[0];
        enemyCol = next[1];

        // Contact: enemy lands on the player, or the two swapped cells (the
        // player stepped into the enemy's old cell as the enemy left it).
        boolean sameCell = (enemyRow == charRow && enemyCol == charCol);
        boolean swapped = (oldER == charRow && oldEC == charCol);
        if (sameCell || swapped) {
            resetPositions();
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP:
            case KeyEvent.VK_W:
                movePlayer(-1, 0, Maze.wallN());
                break;
            case KeyEvent.VK_DOWN:
            case KeyEvent.VK_S:
                movePlayer(1, 0, Maze.wallS());
                break;
            case KeyEvent.VK_LEFT:
            case KeyEvent.VK_A:
                movePlayer(0, -1, Maze.wallW());
                break;
            case KeyEvent.VK_RIGHT:
            case KeyEvent.VK_D:
                movePlayer(0, 1, Maze.wallE());
                break;
            default:
                break; // ignore other keys
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        // Not needed for one-cell-per-press movement
    }

    @Override
    public void keyTyped(KeyEvent e) {
        // Not needed for one-cell-per-press movement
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

        // Position the enemy at the center of its cell; aspect-fit it to the cell
        double ex = MARGIN + enemyCol * cw + cw / 2.0;
        double ey = MARGIN + enemyRow * ch + ch / 2.0;
        // Slightly inset so the sprite doesn't touch the walls
        int fitW = cw - WALL_STROKE;
        int fitH = ch - WALL_STROKE;
        enemy.setCellSize(fitW, fitH);
        enemy.draw(g2, ex, ey, getWidth(), getHeight());

        drawOrbs(g2, cw, ch);
        drawOrbCounter(g2);
    }

    // Draw every orb that has not yet been collected, centered in its cell
    private void drawOrbs(Graphics2D g2, int cw, int ch) {
        orbSprite.setCellSize(cw - WALL_STROKE, ch - WALL_STROKE);
        for (int i = 0; i < ORB_COUNT; i++) {
            if (!orbAlive[i]) {
                continue;
            }
            double ox = MARGIN + orbCol[i] * cw + cw / 2.0;
            double oy = MARGIN + orbRow[i] * ch + ch / 2.0;
            orbSprite.draw(g2, ox, oy, getWidth(), getHeight());
        }
    }

    // Draw the remaining-orb counter in the top-right corner of the panel
    private void drawOrbCounter(Graphics2D g2) {
        String text = "Orbs: " + orbsRemaining;
        g2.setFont(getFont().deriveFont(Font.BOLD, 20f));
        FontMetrics fm = g2.getFontMetrics();
        int textW = fm.stringWidth(text);
        int pad = 10;
        int boxX = getWidth() - textW - pad * 2 - 10;
        int boxY = 10;
        int boxW = textW + pad * 2;
        int boxH = fm.getHeight() + pad;

        // Semi-transparent backing for readability over the maze
        g2.setColor(new Color(0, 0, 0, 140));
        g2.fillRoundRect(boxX, boxY, boxW, boxH, 12, 12);

        g2.setColor(Color.WHITE);
        g2.drawString(text, boxX + pad, boxY + pad + fm.getAscent());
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
