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
    // The enemy sprite (draws Freddy.png, chases the player)
    private final Enemy enemy;
    // Second enemy sprite (draws Bonnie.png), active from level 2; can pass walls
    private final Enemy bonnie;
    // Sprites drawn through the generic Sprite interface (kept for extensibility)
    private final ArrayList<Sprite> sprites;
    // Button (top-left) that restarts the level, resetting everything to defaults
    private JButton restartButton;

    // Padding (in pixels) kept around the maze inside the panel
    private static final int MARGIN = 20;
    // Height of the header band (at the top) that holds the Restart button and
    // the level/orb HUD, kept clear of (above) the maze playfield.
    private static final int HEADER_HEIGHT = 100;
    // Thickness of the maze wall lines
    private static final int WALL_STROKE = 3;

    // Image used for the first enemy
    private static final String ENEMY_IMAGE = "Freddy.png";
    // How often (milliseconds) the enemy takes one autonomous step
    private static final int ENEMY_MOVE_MS = 500;
    // Image used for the second enemy (Bonnie), active from level 2 onward
    private static final String BONNIE_IMAGE = "Bonnie.png";
    // How often (milliseconds) Bonnie takes one autonomous wall-phasing step
    private static final int BONNIE_MOVE_MS = 1000;

    // Number of levels; winning the final level ends the game
    private static final int FINAL_LEVEL = 2;
    // The level currently being played (1-indexed)
    private int level = 1;

    // Total player lives across the whole game (not per level)
    private static final int TOTAL_LIVES = 3;
    // Remaining lives; rendered as hearts. Reduced each time an enemy catches the
    // player. Losing a life returns the player to the level start (items intact);
    // only reaching 0 ends the game.
    private int lives = TOTAL_LIVES;
    // Current cell of Bonnie and whether it is on the board this level
    private int bonnieRow = 0;
    private int bonnieCol = 0;
    private boolean bonnieActive = false;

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
    // Seeded from the clock so orb/boost placement differs on every run
    private final java.util.Random rng = new java.util.Random(System.nanoTime());

    // Number of speed-boost power-ups to scatter through the maze
    private static final int BOOST_COUNT = 3;
    // How long (milliseconds) a collected boost lasts
    private static final long BOOST_DURATION_MS = 5000;
    // Parallel arrays for the boost power-ups (one shared sprite renders them)
    private final int[] boostRow = new int[BOOST_COUNT];
    private final int[] boostCol = new int[BOOST_COUNT];
    private final boolean[] boostAlive = new boolean[BOOST_COUNT];
    private final SpeedBoost boostSprite = new SpeedBoost();
    // Wall-clock time (ms) until which the 2x speed boost is active (0 = none)
    private long boostUntilMs = 0L;

    // True once all orbs are collected: the game freezes and a win message shows
    private boolean gameWon = false;

    // True while the title screen is shown (on launch and after the player dies);
    // while it is, the maze is hidden and no entities move.
    private boolean showingTitle = true;
    // Button on the title screen that starts (or restarts) the game
    private JButton startButton;
    // Button shown on the win screen that returns the player to the title screen
    private JButton titleButton;

    public GamePanel(Color color, Maze maze) {
        this.maze = maze;
        this.sprites = new ArrayList<>();
        this.character = new Character(0, 0, 8);
        this.sprites.add(this.character);
        this.enemy = new Enemy(ENEMY_IMAGE);
        this.sprites.add(this.enemy);
        this.bonnie = new Enemy(BONNIE_IMAGE);
        this.sprites.add(this.bonnie);

        // Enemy always spawns at the cell furthest from the player
        spawnEnemy();

        // Scatter the collectible orbs across the maze
        spawnOrbs();

        // Place speed-boost power-ups on cells free of player/enemy/orb
        spawnBoosts();

        setFocusable(true);
        setBackground(color);

        // Use no layout manager so the restart button can be pinned to the
        // top-left corner over the maze (its bounds are set in doLayout()).
        setLayout(null);
        restartButton = new JButton("Restart");
        restartButton.setFocusable(false); // keep keyboard focus on the panel
        restartButton.addActionListener(e -> resetGame());
        add(restartButton);

        // Start button lives on the title screen (centered in doLayout())
        startButton = new JButton("Start Game");
        startButton.setFocusable(false);
        startButton.addActionListener(e -> startGame());
        add(startButton);

        // Return-to-title button lives on the win screen (centered in doLayout())
        titleButton = new JButton("Return to Title");
        titleButton.setFocusable(false);
        titleButton.addActionListener(e -> showTitle());
        add(titleButton);

        // Begin on the title screen
        updateButtonVisibility();

        // Handle keyboard input: arrow keys and WASD move the player one cell
        addKeyListener(this);

        // The enemy moves on its own, one cell every 500 ms, independent of input
        new Timer(ENEMY_MOVE_MS, e -> {
            stepEnemy();
            repaint();
        }).start();

        // Bonnie moves on its own, one wall-phasing cell every 750 ms (level 2+)
        new Timer(BONNIE_MOVE_MS, e -> {
            stepBonnie();
            repaint();
        }).start();

        // Redraw on a fixed interval so the render loop is live
        new Timer(64, e -> repaint()).start();
    }

    /*
     * Restores the level to its initial state: player and enemy back at spawn,
     * all orbs and boosts re-scattered, counters and timers reset, and the win
     * overlay cleared.
     */
    private void resetGame() {
        // Restart the whole game from level 1 (same maze, re-scattered items)
        lives = TOTAL_LIVES; // a full restart refills lives
        startLevel(1);
        // Keep arrow keys working after the button steals focus on click
        requestFocusInWindow();
    }

    /*
     * Pressing K skips the current level: it advances to the next one, or, if the
     * player is already on the final level, shows the victory screen. No-op once
     * the game has been won (everything is frozen).
     */
    private void skipLevel() {
        if (gameWon) {
            return;
        }
        if (level < FINAL_LEVEL) {
            startLevel(level + 1);
        } else {
            gameWon = true; // on the last level -> show the victory screen
            updateButtonVisibility(); // reveal the Return-to-title button
        }
        repaint();
    }

    @Override
    public void doLayout() {
        super.doLayout();
        // Pin the restart button to the top-left corner over the maze
        if (restartButton != null) {
            int pad = 6;
            Dimension pref = restartButton.getPreferredSize();
            restartButton.setBounds(pad, pad, pref.width, pref.height);
        }
        // Center the Start button horizontally, below the controls text
        if (startButton != null) {
            Dimension pref = startButton.getPreferredSize();
            int bx = (getWidth() - pref.width) / 2;
            int by = (int) (getHeight() * 0.80);
            startButton.setBounds(bx, by, pref.width, pref.height);
        }
        // Center the Return-to-title button below the victory text
        if (titleButton != null) {
            Dimension pref = titleButton.getPreferredSize();
            int bx = (getWidth() - pref.width) / 2;
            int by = (int) (getHeight() * 0.62);
            titleButton.setBounds(bx, by, pref.width, pref.height);
        }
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

    /*
     * Places Bonnie at the top-right corner cell (in bounds; walls are edges, so
     * every cell is valid floor). Bonnie only appears from level 2 onward.
     */
    private void spawnBonnie() {
        this.bonnieRow = 0;
        this.bonnieCol = maze.getCols() - 1;
    }

    /*
     * Sets up a fresh play of the given level: same maze layout, but the player,
     * enemy, and all orbs/boosts are reset and re-scattered. Bonnie joins from
     * level 2 onward. The win overlay is cleared.
     */
    private void startLevel(int lvl) {
        this.level = lvl;
        charRow = PLAYER_START_ROW;
        charCol = PLAYER_START_COL;
        gameWon = false;
        boostUntilMs = 0L;
        orbsRemaining = ORB_COUNT;
        for (int i = 0; i < ORB_COUNT; i++) {
            orbAlive[i] = false;
        }
        for (int i = 0; i < BOOST_COUNT; i++) {
            boostAlive[i] = false;
        }
        spawnEnemy();
        // Place Bonnie (level 2+) before spawns so boosts avoid its cell too
        bonnieActive = (lvl >= 2);
        if (bonnieActive) {
            spawnBonnie();
        }
        spawnOrbs();
        spawnBoosts();
        repaint();
    }

    /*
     * Called when an enemy catches the player. The player loses one life: with
     * lives remaining, they are sent back to the current level's starting cell
     * while the orbs and power-ups stay exactly as they were; only after all
     * lives are lost does the game end (returning to the title screen).
     */
    private void resetPositions() {
        lives--;
        if (lives <= 0) {
            lives = 0;
            showTitle(); // all lives lost -> game over
        } else {
            respawnPlayer(); // return to this level's start, items unchanged
        }
    }

    /*
     * Returns the player to the current level's start and re-spawns the enemies
     * (so the player is not instantly caught again) WITHOUT touching the orb or
     * power-up layout, which persists across lives within a run.
     */
    private void respawnPlayer() {
        charRow = PLAYER_START_ROW;
        charCol = PLAYER_START_COL;
        spawnEnemy();
        if (bonnieActive) {
            spawnBonnie();
        }
        repaint();
    }

    /*
     * Returns the game to the title screen: the maze and all entities are hidden
     * and frozen until the player presses Start.
     */
    private void showTitle() {
        showingTitle = true;
        gameWon = false;
        updateButtonVisibility();
        repaint();
    }

    /*
     * Starts (or restarts) a fresh run from level 1 and leaves the title screen.
     */
    private void startGame() {
        showingTitle = false;
        lives = TOTAL_LIVES; // a fresh run starts with all lives
        startLevel(1);
        updateButtonVisibility();
        requestFocusInWindow();
    }

    /*
     * Keeps the overlay buttons in sync with the current screen: Start shows on
     * the title screen, the Return-to-title button on the win screen, and the
     * in-game Restart button only while actively playing (not on title/win).
     */
    private void updateButtonVisibility() {
        boolean playing = !showingTitle && !gameWon;
        if (startButton != null) {
            startButton.setVisible(showingTitle);
        }
        if (titleButton != null) {
            titleButton.setVisible(!showingTitle && gameWon);
        }
        if (restartButton != null) {
            restartButton.setVisible(playing);
        }
    }

    /*
     * Moves Bonnie one cell toward the player. Unlike Freddy, Bonnie ignores the
     * maze walls (it phases through them) but is confined to the maze bounds: it
     * only steps to an adjacent cell that stays inside the grid.
     */
    private void stepBonnie() {
        if (showingTitle || !bonnieActive || gameWon) {
            return;
        }
        int rows = maze.getRows();
        int cols = maze.getCols();
        int dr = Integer.compare(charRow, bonnieRow);
        int dc = Integer.compare(charCol, bonnieCol);
        // Chase greedily along the axis with the larger remaining distance.
        if (Math.abs(charRow - bonnieRow) >= Math.abs(charCol - bonnieCol)) {
            if (!bonnieStep(dr, 0, rows, cols)) {
                bonnieStep(0, dc, rows, cols);
            }
        } else {
            if (!bonnieStep(0, dc, rows, cols)) {
                bonnieStep(dr, 0, rows, cols);
            }
        }
        if (bonnieRow == charRow && bonnieCol == charCol) {
            resetPositions(); // Bonnie caught the player -> back to level 1
        }
    }

    // Try to move Bonnie by (dr, dc); returns false if that leaves the maze.
    private boolean bonnieStep(int dr, int dc, int rows, int cols) {
        if (dr == 0 && dc == 0) {
            return false;
        }
        int nr = bonnieRow + dr;
        int nc = bonnieCol + dc;
        if (nr < 0 || nr >= rows || nc < 0 || nc >= cols) {
            return false; // cannot leave the maze confinement
        }
        bonnieRow = nr;
        bonnieCol = nc;
        return true;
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

    /*
     * True if the given cell is currently occupied by the player, the enemy, or
     * a still-alive orb. Used so boosts never spawn on top of another sprite.
     */
    private boolean isCellOccupied(int r, int c) {
        if (r == charRow && c == charCol) {
            return true;
        }
        if (r == enemyRow && c == enemyCol) {
            return true;
        }
        if (bonnieActive && r == bonnieRow && c == bonnieCol) {
            return true;
        }
        for (int i = 0; i < ORB_COUNT; i++) {
            if (orbAlive[i] && orbRow[i] == r && orbCol[i] == c) {
                return true;
            }
        }
        return false;
    }

    /*
     * Places BOOST_COUNT speed-boost power-ups in randomly chosen, distinct
     * in-bounds cells that are not occupied by the player, enemy, or any orb.
     * Cells are the grid squares inside the maze (walls live on edges between
     * cells), so every valid (row, col) is guaranteed inside the maze and never
     * inside a wall.
     */
    private void spawnBoosts() {
        int rows = maze.getRows();
        int cols = maze.getCols();
        java.util.List<int[]> free = new java.util.ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (!isCellOccupied(r, c)) {
                    free.add(new int[] { r, c });
                }
            }
        }
        java.util.Collections.shuffle(free, rng);
        int n = Math.min(BOOST_COUNT, free.size());
        for (int i = 0; i < BOOST_COUNT; i++) {
            if (i < n) {
                boostRow[i] = free.get(i)[0];
                boostCol[i] = free.get(i)[1];
                boostAlive[i] = true;
            } else {
                boostAlive[i] = false; // not enough free cells
            }
        }
    }

    // ---- Keyboard input (KeyListener) -------------------------------------

    /*
     * Moves the character in the requested direction, one cell per step, but only
     * if no wall blocks an edge. Normally one cell per key press; while a speed
     * boost is active the player moves up to two cells (the second step is skipped
     * if a wall or a game-over contact occurs on the first).
     */
    private void movePlayer(int dr, int dc, int wallBit) {
        if (showingTitle || gameWon) {
            return; // title screen / game over: player is frozen
        }
        int steps = isBoostActive() ? 2 : 1;
        int levelAtStart = level;
        for (int s = 0; s < steps; s++) {
            if (maze.hasWall(charRow, charCol, wallBit)) {
                break; // wall blocks this direction; stop stepping
            }
            charRow += dr;
            charCol += dc;
            // Only the player picks up orbs and boosts (the enemy does not)
            collectOrbs();
            collectBoost();
            // A level change or win repositioned the player; stop this keypress
            if (gameWon || level != levelAtStart) {
                break;
            }
            // Contact with an enemy ends the game and resets to level 1
            if ((enemyRow == charRow && enemyCol == charCol)
                    || (bonnieActive && bonnieRow == charRow && bonnieCol == charCol)) {
                resetPositions();
                break;
            }
        }
        repaint();
    }

    // True while the 2x speed boost is still within its active time window
    private boolean isBoostActive() {
        return System.currentTimeMillis() < boostUntilMs;
    }

    /*
     * If the player is standing on an alive speed boost, consume it and start a
     * fresh BOOST_DURATION_MS window (re-picking up simply refreshes the timer).
     */
    private void collectBoost() {
        for (int i = 0; i < BOOST_COUNT; i++) {
            if (boostAlive[i] && boostRow[i] == charRow && boostCol[i] == charCol) {
                boostAlive[i] = false;
                boostUntilMs = System.currentTimeMillis() + BOOST_DURATION_MS;
                break; // at most one boost per cell
            }
        }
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
                if (orbsRemaining <= 0) {
                    if (level < FINAL_LEVEL) {
                        startLevel(level + 1); // clear this level -> next level
                    } else {
                        gameWon = true; // final level cleared -> win, freeze
                        updateButtonVisibility(); // reveal the Return-to-title button
                    }
                }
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
        if (showingTitle || gameWon) {
            return; // title screen / game over: enemy is frozen
        }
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
        if (showingTitle) {
            return; // ignore movement keys on the title screen
        }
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
            case KeyEvent.VK_K:
                skipLevel();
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
        // Reserve the header band at the top and MARGIN at the bottom so the
        // maze sits entirely below the HUD (never overlapping it).
        int usable = getHeight() - HEADER_HEIGHT - MARGIN;
        return Math.max(1, usable / maze.getRows());
    }

    @Override
    protected void paintComponent(Graphics g) {
        // This super call is required! (also paints the background color)
        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        if (showingTitle) {
            drawTitleScreen(g2);
            return; // maze and entities stay hidden until the game starts
        }

        int cw = cellWidth();
        int ch = cellHeight();

        drawMaze(g2, cw, ch);

        // Position the character at the center of its current cell, then draw
        double cx = MARGIN + charCol * cw + cw / 2.0;
        double cy = HEADER_HEIGHT + charRow * ch + ch / 2.0;
        int radius = (int) (Math.min(cw, ch) * 0.32);
        character.setRadius(radius);
        character.draw(g2, cx, cy, getWidth(), getHeight());

        // Position the enemy at the center of its cell; aspect-fit it to the cell
        double ex = MARGIN + enemyCol * cw + cw / 2.0;
        double ey = HEADER_HEIGHT + enemyRow * ch + ch / 2.0;
        // Slightly inset so the sprite doesn't touch the walls
        int fitW = cw - WALL_STROKE;
        int fitH = ch - WALL_STROKE;
        enemy.setCellSize(fitW, fitH);
        enemy.draw(g2, ex, ey, getWidth(), getHeight());

        // Draw Bonnie (from level 2 onward) at its cell center, aspect-fit to cell
        if (bonnieActive) {
            double bx = MARGIN + bonnieCol * cw + cw / 2.0;
            double by = HEADER_HEIGHT + bonnieRow * ch + ch / 2.0;
            bonnie.setCellSize(fitW, fitH);
            bonnie.draw(g2, bx, by, getWidth(), getHeight());
        }

        drawOrbs(g2, cw, ch);
        drawBoosts(g2, cw, ch);
        drawOrbCounter(g2);
        drawHearts(g2);
        drawBoostIndicator(g2);

        if (gameWon) {
            drawWinOverlay(g2);
        }
    }

    /*
     * Draws the centered win message over the (frozen) maze once all orbs have
     * been collected. The maze, player, and enemy stay visible as the background.
     */
    private void drawWinOverlay(Graphics2D g2) {
        String text = "Congrats! You have beaten the game";
        g2.setFont(getFont().deriveFont(Font.BOLD, 36f));
        FontMetrics fm = g2.getFontMetrics();
        int textW = fm.stringWidth(text);
        int textH = fm.getHeight();
        int x = (getWidth() - textW) / 2;
        int y = (getHeight() + textH) / 2 - fm.getDescent();
        int pad = 18;

        // Semi-transparent panel behind the text so it stays readable over the maze
        g2.setColor(new Color(0, 0, 0, 180));
        g2.fillRoundRect(x - pad, y - fm.getAscent() - pad,
                textW + pad * 2, textH + pad * 2, 20, 20);
        g2.setColor(Color.WHITE);
        g2.drawString(text, x, y);
    }

    /*
     * Draws the title screen shown at launch and after the player dies: the game
     * title, a summary of the controls, and (via the Start button component) a
     * button to begin play.
     */
    private void drawTitleScreen(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();

        // Dark backdrop so the title text stands out
        g2.setColor(new Color(12, 14, 22));
        g2.fillRect(0, 0, w, h);

        // Title
        g2.setColor(new Color(255, 200, 60));
        g2.setFont(getFont().deriveFont(Font.BOLD, 54f));
        FontMetrics tfm = g2.getFontMetrics();
        String title = "Animatronic Maze";
        g2.drawString(title, (w - tfm.stringWidth(title)) / 2, (int) (h * 0.26));

        // Controls information
        g2.setColor(Color.WHITE);
        g2.setFont(getFont().deriveFont(Font.BOLD, 22f));
        FontMetrics cfm = g2.getFontMetrics();
        String heading = "How to play";
        g2.drawString(heading, (w - cfm.stringWidth(heading)) / 2, (int) (h * 0.38));

        g2.setFont(getFont().deriveFont(Font.PLAIN, 18f));
        FontMetrics lfm = g2.getFontMetrics();
        String[] lines = {
            "Move with the arrow keys or W, A, S, and D.",
            "Collect all the orbs to clear the maze.",
            "Grab a blue rocket for a 2x speed boost for 5 seconds.",
            "Avoid the animatronics: Freddy, and Bonnie from level 2 onward.",
            "Press K to skip the current level."
        };
        int lineY = (int) (h * 0.46);
        int lineGap = lfm.getHeight() + 6;
        for (String line : lines) {
            g2.drawString(line, (w - lfm.stringWidth(line)) / 2, lineY);
            lineY += lineGap;
        }
    }

    // Draw every speed boost that has not yet been collected, centered in its cell
    private void drawBoosts(Graphics2D g2, int cw, int ch) {
        boostSprite.setCellSize(cw - WALL_STROKE, ch - WALL_STROKE);
        for (int i = 0; i < BOOST_COUNT; i++) {
            if (!boostAlive[i]) {
                continue;
            }
            double bx = MARGIN + boostCol[i] * cw + cw / 2.0;
            double by = HEADER_HEIGHT + boostRow[i] * ch + ch / 2.0;
            boostSprite.draw(g2, bx, by, getWidth(), getHeight());
        }
    }

    // Show an active-boost indicator (with remaining seconds) under the counter
    private void drawBoostIndicator(Graphics2D g2) {
        long remaining = boostUntilMs - System.currentTimeMillis();
        if (remaining <= 0) {
            return; // boost not active
        }
        String text = "BOOST 2x  " + String.format("%.1fs", remaining / 1000.0);
        g2.setFont(getFont().deriveFont(Font.BOLD, 18f));
        FontMetrics fm = g2.getFontMetrics();
        int textW = fm.stringWidth(text);
        int pad = 8;
        int boxW = textW + pad * 2;
        int boxH = fm.getHeight() + pad;
        int boxX = getWidth() - boxW - 10;
        int boxY = 10 + fm.getHeight() + 30; // below the orb counter box

        g2.setColor(new Color(0, 60, 160, 200));
        g2.fillRoundRect(boxX, boxY, boxW, boxH, 12, 12);
        g2.setColor(Color.WHITE);
        g2.drawString(text, boxX + pad, boxY + pad + fm.getAscent());
    }

    // Draw every orb that has not yet been collected, centered in its cell
    private void drawOrbs(Graphics2D g2, int cw, int ch) {
        orbSprite.setCellSize(cw - WALL_STROKE, ch - WALL_STROKE);
        for (int i = 0; i < ORB_COUNT; i++) {
            if (!orbAlive[i]) {
                continue;
            }
            double ox = MARGIN + orbCol[i] * cw + cw / 2.0;
            double oy = HEADER_HEIGHT + orbRow[i] * ch + ch / 2.0;
            orbSprite.draw(g2, ox, oy, getWidth(), getHeight());
        }
    }

    // Draw the remaining-orb counter in the top-right corner of the panel
    private void drawOrbCounter(Graphics2D g2) {
        String text = "Level " + level + "  Orbs: " + orbsRemaining;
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

    /*
     * Renders the player's remaining lives as a row of hearts in the header band,
     * just below the Restart button. Filled hearts are red (still in play); lost
     * hearts are drawn greyed out so the total (3) is always visible.
     */
    private void drawHearts(Graphics2D g2) {
        int size = 26;          // heart bounding box
        int gap = 10;           // spacing between hearts
        int startX = 8;         // align roughly under the Restart button
        int startY = 48;        // below the button, inside the header band

        for (int i = 0; i < TOTAL_LIVES; i++) {
            int x = startX + i * (size + gap);
            int y = startY;
            boolean alive = i < lives;
            // Heart shape (two top lobes + pointed bottom) as a polygon
            java.awt.geom.Path2D heart = new java.awt.geom.Path2D.Double();
            double w = size;
            double h = size;
            heart.moveTo(x + w / 2.0, y + h);                 // bottom tip
            heart.curveTo(x - w * 0.1, y + h * 0.5, x + w * 0.05, y - h * 0.1, x + w / 2.0, y + h * 0.35);
            heart.curveTo(x + w * 0.95, y - h * 0.1, x + w * 1.1, y + h * 0.5, x + w / 2.0, y + h);
            heart.closePath();

            g2.setColor(alive ? new Color(220, 40, 60) : new Color(110, 110, 110));
            g2.fill(heart);
            g2.setColor(alive ? new Color(150, 20, 35) : new Color(80, 80, 80));
            g2.setStroke(new BasicStroke(2f));
            g2.draw(heart);
        }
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
                int y = HEADER_HEIGHT + r * ch;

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
