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
    // Third enemy sprite (draws Foxy.png), active only on the final level; fast
    private final Enemy foxy;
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
    // Image used for the third enemy (Foxy), active only on the final level
    private static final String FOXY_IMAGE = "Foxy.png";
    // Animated jumpscare GIFs shown (instead of the shake) when each enemy catches
    // the player.
    private static final String FREDDY_SCARE_GIF = "FreddyJumpscare.gif";
    private static final String BONNIE_SCARE_GIF = "BonnieJumpscare.gif";
    private static final String FOXY_SCARE_GIF = "FoxyJumpscare.gif";
    // How often (milliseconds) Bonnie takes one autonomous wall-phasing step
    private static final int BONNIE_MOVE_MS = 1000;
    // How often (milliseconds) Foxy takes one autonomous step (very fast)
    private static final int FOXY_MOVE_MS = 250;
    // How long (milliseconds) the player is stunned after Foxy catches them
    private static final long FOXY_PLAYER_STUN_MS = 3000;
    // How long (milliseconds) Foxy is unable to chase after catching the player
    private static final long FOXY_COOLDOWN_MS = 10000;

    // Number of levels; winning the final level ends the game
    private static final int FINAL_LEVEL = 3;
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
    // Current cell of Foxy and whether it is on the board this level (final only)
    private int foxyRow = 0;
    private int foxyCol = 0;
    private boolean foxyActive = false;
    // Wall-clock time (ms) until which Foxy is on cooldown and cannot chase
    private long foxyCooldownUntilMs = 0L;
    // Wall-clock time (ms) until which the player is stunned and cannot move
    private long playerStunUntilMs = 0L;

    // Cell where the character starts (top-left corner)
    private static final int PLAYER_START_ROW = 0;
    private static final int PLAYER_START_COL = 0;
    private int charRow = PLAYER_START_ROW;
    private int charCol = PLAYER_START_COL;

    // Current cell of the enemy
    private int enemyRow = 0;
    private int enemyCol = 0;

    // Maximum orbs in any level; the per-level active count is orbsForLevel().
    // Arrays are sized to this so the largest level (the final one) fits.
    private static final int MAX_ORB_COUNT = 100;
    // Orbs still left to collect in the current level (counts down to 0)
    private int orbsRemaining = 0;
    // Parallel arrays: orb i lives at (orbRow[i], orbCol[i]) and is shown while
    // orbAlive[i] is true. One shared sprite instance renders each orb.
    private final int[] orbRow = new int[MAX_ORB_COUNT];
    private final int[] orbCol = new int[MAX_ORB_COUNT];
    private final boolean[] orbAlive = new boolean[MAX_ORB_COUNT];
    private final Orb orbSprite = new Orb();
    // Seeded from the clock so orb/power-up placement differs on every run
    private final java.util.Random rng = new java.util.Random(System.nanoTime());

    // Maximum freeze power-ups in any level; per-level count is freezesForLevel().
    private static final int MAX_FREEZE_COUNT = 3;
    // How long (milliseconds) a collected freeze stuns all the enemies
    private static final long FREEZE_DURATION_MS = 5000;
    // Parallel arrays for the freeze power-ups (one shared sprite renders them)
    private final int[] freezeRow = new int[MAX_FREEZE_COUNT];
    private final int[] freezeCol = new int[MAX_FREEZE_COUNT];
    private final boolean[] freezeAlive = new boolean[MAX_FREEZE_COUNT];
    private final FreezePower freezeSprite = new FreezePower();
    // Wall-clock time (ms) until which the enemies are frozen in place (0 = none)
    private long freezeUntilMs = 0L;

    // True once all orbs are collected: the game freezes and a win message shows
    private boolean gameWon = false;

    // True once the player has lost all lives: the maze freezes and a lose message
    // with a Return-to-title button is shown.
    private boolean gameLost = false;

    // True while the title screen is shown (on launch and after the player dies);
    // while it is, the maze is hidden and no entities move.
    private boolean showingTitle = true;
    // Button on the title screen that starts (or restarts) the game
    private JButton startButton;
    // Button shown on the win screen that returns the player to the title screen
    private JButton titleButton;

    // Facing angle (degrees, clockwise, 0 = upright) of each sprite, updated to
    // point the way it last travelled.
    private double charFacing = 0.0;
    private double enemyFacing = 0.0;
    private double bonnieFacing = 0.0;
    private double foxyFacing = 0.0;

    // How long (ms) the enemy shakes on screen when it catches the player before
    // the game continues (losing a life / respawning).
    private static final int JUMPSCARE_MS = 500;
    // True while the jumpscare shake is playing: all timers and input are frozen
    // and the maze stays still.
    private boolean jumpingScare = false;
    // Which enemy is playing the jumpscare: 0 = Freddy, 1 = Bonnie, 2 = Foxy.
    private int jumpscareEnemy = 0;
    // Animated jumpscare GIFs (loaded as Image so drawImage with an observer plays
    // their frames). Null if a file could not be loaded; the shake is the fallback.
    private final java.awt.Image freddyScare;
    private final java.awt.Image bonnieScare;
    private final java.awt.Image foxyScare;
    // One-shot Swing timer that ends the jumpscare after JUMPSCARE_MS.
    private javax.swing.Timer jumpscareTimer;
    // Reused RNG for the violent shake jitter.
    private final java.util.Random shakeRng = new java.util.Random();

    /*
     * Draws an animated jumpscare GIF aspect-fit and centered inside the given
     * cell-sized box (maxW x maxH) about the center point (cx, cy). The panel is
     * used as the ImageObserver so the GIF's frames advance on every redraw.
     * Returns true if it drew the image, false if img is null (caller falls back).
     */
    private boolean drawScareGif(Graphics2D g2, java.awt.Image img,
            double cx, double cy, int maxW, int maxH) {
        if (img == null) {
            return false;
        }
        int iw = img.getWidth(this);
        int ih = img.getHeight(this);
        if (iw <= 0 || ih <= 0) {
            return false;
        }
        double scale = Math.min((double) maxW / iw, (double) maxH / ih);
        int dw = (int) Math.round(iw * scale);
        int dh = (int) Math.round(ih * scale);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(img, (int) Math.round(cx - dw / 2.0),
                (int) Math.round(cy - dh / 2.0), dw, dh, this);
        return true;
    }

    // Loads an animated GIF as an Image whose frames advance automatically when it
    // is drawn with an ImageObserver (the panel itself). Returns null if the file
    // is missing or unreadable, so callers can fall back to the shake.
    private java.awt.Image loadGif(String filename) {
        try {
            java.awt.Image img = new ImageIcon(filename).getImage();
            if (img == null || img.getWidth(null) <= 0) {
                return null;
            }
            return img;
        } catch (Exception e) {
            return null;
        }
    }

    // Converts a (dr, dc) step into a clockwise facing angle in degrees, assuming
    // the sprite's upright pose faces up.
    private static double angleFor(int dr, int dc) {
        if (dr == 0 && dc == 0) {
            return 0.0;
        }
        // Negated so each sprite faces the reverse of its travel (up shows the
        // down pose, right shows the left pose, and vice versa).
        return Math.toDegrees(Math.atan2(-dc, dr));
    }

    public GamePanel(Color color, Maze maze) {
        this.maze = maze;
        this.sprites = new ArrayList<>();
        this.character = new Character(0, 0, 8);
        this.sprites.add(this.character);
        this.enemy = new Enemy(ENEMY_IMAGE);
        this.sprites.add(this.enemy);
        this.bonnie = new Enemy(BONNIE_IMAGE);
        this.sprites.add(this.bonnie);
        this.foxy = new Enemy(FOXY_IMAGE);
        this.sprites.add(this.foxy);

        // Load the animated jumpscare GIFs (null if the file is missing)
        this.freddyScare = loadGif(FREDDY_SCARE_GIF);
        this.bonnieScare = loadGif(BONNIE_SCARE_GIF);
        this.foxyScare = loadGif(FOXY_SCARE_GIF);

        // Enemy always spawns at the cell furthest from the player
        spawnEnemy();

        // Scatter the collectible orbs across the maze
        spawnOrbs();

        // Place freeze power-ups on cells free of player/enemy/orb
        spawnFreezes();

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
            if (!jumpingScare) {
                stepEnemy();
            }
            repaint();
        }).start();

        // Bonnie moves on its own, one wall-phasing cell every 1000 ms (level 2+)
        new Timer(BONNIE_MOVE_MS, e -> {
            if (!jumpingScare) {
                stepBonnie();
            }
            repaint();
        }).start();

        // Foxy moves on its own, one cell every 250 ms (final level only)
        new Timer(FOXY_MOVE_MS, e -> {
            if (!jumpingScare) {
                stepFoxy();
            }
            repaint();
        }).start();

        // One-shot timer that ends the jumpscare shake after JUMPSCARE_MS and lets
        // the game continue (lose a life / respawn / game over).
        Timer scareTimer = new Timer(JUMPSCARE_MS, null);
        scareTimer.setRepeats(false);
        scareTimer.addActionListener(e -> endJumpscare());
        jumpscareTimer = scareTimer;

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
     * Number of orbs to scatter for a given level: 70 in the first two levels and
     * the full 100 in the final (third) level.
     */
    private static int orbsForLevel(int lvl) {
        return lvl >= FINAL_LEVEL ? 100 : 70;
    }

    /*
     * Number of freeze power-ups to scatter for a given level: 3 in the first two
     * levels and only 1 in the final (third) level.
     */
    private static int freezesForLevel(int lvl) {
        return lvl >= FINAL_LEVEL ? 1 : 3;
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
     * Places Foxy at the bottom-left corner cell. Foxy only appears on the final
     * level. Its chase cooldown is cleared so it begins chasing immediately.
     */
    private void spawnFoxy() {
        this.foxyRow = maze.getRows() - 1;
        this.foxyCol = 0;
        this.foxyCooldownUntilMs = 0L;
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
        gameLost = false;
        // Cancel any pending jumpscare so a restart/start cannot be followed by a
        // stray life-loss when its timer fires.
        jumpingScare = false;
        if (jumpscareTimer != null) {
            jumpscareTimer.stop();
        }
        freezeUntilMs = 0L;
        // Clear any lingering Foxy cooldown / player stun when a (re)start happens
        foxyCooldownUntilMs = 0L;
        playerStunUntilMs = 0L;
        orbsRemaining = orbsForLevel(lvl);
        for (int i = 0; i < MAX_ORB_COUNT; i++) {
            orbAlive[i] = false;
        }
        for (int i = 0; i < MAX_FREEZE_COUNT; i++) {
            freezeAlive[i] = false;
        }
        spawnEnemy();
        // Place Bonnie (level 2+) before spawns so power-ups avoid its cell too
        bonnieActive = (lvl >= 2);
        if (bonnieActive) {
            spawnBonnie();
        }
        // Place Foxy only on the final level (also before spawns to avoid overlap)
        foxyActive = (lvl >= FINAL_LEVEL);
        if (foxyActive) {
            spawnFoxy();
        }
        spawnOrbs();
        spawnFreezes();
        repaint();
    }

    /*
     * Called when an enemy catches the player. Instead of resolving immediately,
     * it freezes the screen and plays a brief jumpscare shake on the catching
     * enemy (0 = Freddy, 1 = Bonnie, 2 = Foxy). The real consequence (lose a life
     * / respawn / game over, or Foxy's stun + cooldown) is applied by
     * endJumpscare() once the shake finishes.
     */
    private void resetPositions(int whichEnemy) {
        if (jumpingScare) {
            return; // already shaking; ignore repeat contacts
        }
        jumpingScare = true;
        jumpscareEnemy = whichEnemy;
        jumpscareTimer.restart();
        repaint();
    }

    /*
     * Runs after the jumpscare shake has played. If Foxy was the catcher the
     * player is simply stunned for FOXY_PLAYER_STUN_MS and Foxy is put on a
     * FOXY_COOLDOWN_MS chase cooldown (no life is lost). Otherwise (Freddy or
     * Bonnie) the player loses one life: with lives remaining they return to the
     * current level's start (orbs/power-ups untouched); only after all lives are
     * lost does the game end.
     */
    private void endJumpscare() {
        jumpingScare = false;
        if (jumpscareEnemy == 2) {
            // Foxy: no life lost. Stun the player and rest Foxy for a while.
            playerStunUntilMs = System.currentTimeMillis() + FOXY_PLAYER_STUN_MS;
            foxyCooldownUntilMs = System.currentTimeMillis() + FOXY_COOLDOWN_MS;
            repaint();
            return;
        }
        // Caught by Freddy or Bonnie: the player effectively dies, so any
        // lingering Foxy stun is cleared along with the life loss.
        playerStunUntilMs = 0L;
        lives--;
        if (lives <= 0) {
            lives = 0;
            // All lives lost: freeze on the current screen with a lose message
            // and a Return-to-title button (the same one used by the win screen).
            gameLost = true;
            updateButtonVisibility();
        } else {
            respawnPlayer(); // return to this level's start, items unchanged
        }
        repaint();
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
        if (foxyActive) {
            spawnFoxy();
        }
        repaint();
    }

    // True while the player is stunned by Foxy and cannot move
    private boolean isPlayerStunned() {
        return System.currentTimeMillis() < playerStunUntilMs;
    }

    // True while Foxy is on its post-catch chase cooldown and cannot move
    private boolean isFoxyCoolingDown() {
        return System.currentTimeMillis() < foxyCooldownUntilMs;
    }

    /*
     * Returns the game to the title screen: the maze and all entities are hidden
     * and frozen until the player presses Start.
     */
    private void showTitle() {
        showingTitle = true;
        gameWon = false;
        gameLost = false;
        updateButtonVisibility();
        repaint();
    }

    /*
     * Starts (or restarts) a fresh run from level 1 and leaves the title screen.
     */
    private void startGame() {
        showingTitle = false;
        gameLost = false;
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
        boolean playing = !showingTitle && !gameWon && !gameLost;
        if (startButton != null) {
            startButton.setVisible(showingTitle);
        }
        if (titleButton != null) {
            titleButton.setVisible(!showingTitle && (gameWon || gameLost));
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
        if (showingTitle || !bonnieActive || gameWon || gameLost || jumpingScare
                || isFrozen()) {
            return; // frozen: Bonnie is stunned in place and cannot catch
        }
        int rows = maze.getRows();
        int cols = maze.getCols();
        int dr = Integer.compare(charRow, bonnieRow);
        int dc = Integer.compare(charCol, bonnieCol);
        int oldBR = bonnieRow;
        int oldBC = bonnieCol;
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
        // Turn to face the direction actually travelled this step
        bonnieFacing = angleFor(bonnieRow - oldBR, bonnieCol - oldBC);
        if (bonnieRow == charRow && bonnieCol == charCol) {
            resetPositions(1); // Bonnie caught the player -> jumpscare then lose a life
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
     * Moves Foxy one cell toward the player along a shortest path (it respects
     * the maze walls, like Freddy). Foxy is only on the board on the final level.
     * It does not move while all enemies are frozen (freeze power-up) or while it
     * is on its own post-catch chase cooldown. On contact it triggers a jumpscare;
     * the consequence (player stun + Foxy cooldown, no life lost) is applied by
     * endJumpscare().
     */
    private void stepFoxy() {
        if (showingTitle || !foxyActive || gameWon || gameLost || jumpingScare
                || isFrozen() || isFoxyCoolingDown()) {
            return; // stunned (freeze) or resting (cooldown): Foxy cannot move/catch
        }
        int oldFR = foxyRow;
        int oldFC = foxyCol;
        int[] next = maze.nextStepToward(foxyRow, foxyCol, charRow, charCol);
        foxyRow = next[0];
        foxyCol = next[1];
        foxyFacing = angleFor(foxyRow - oldFR, foxyCol - oldFC);
        // Contact: Foxy lands on the player, or they swapped cells this step
        boolean sameCell = (foxyRow == charRow && foxyCol == charCol);
        boolean swapped = (oldFR == charRow && oldFC == charCol);
        if (sameCell || swapped) {
            resetPositions(2); // Foxy caught the player -> stun, no life lost
        }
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
        int target = orbsForLevel(this.level);
        // Build a list of all valid cells, shuffle, and take the first `target`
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
        int n = Math.min(target, cells.size());
        for (int i = 0; i < MAX_ORB_COUNT; i++) {
            if (i < n) {
                orbRow[i] = cells.get(i)[0];
                orbCol[i] = cells.get(i)[1];
                orbAlive[i] = true;
            } else {
                orbAlive[i] = false; // beyond this level's orb count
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
        if (foxyActive && r == foxyRow && c == foxyCol) {
            return true;
        }
        for (int i = 0; i < MAX_ORB_COUNT; i++) {
            if (orbAlive[i] && orbRow[i] == r && orbCol[i] == c) {
                return true;
            }
        }
        return false;
    }

    /*
     * Places this level's freeze power-ups in randomly chosen, distinct
     * in-bounds cells that are not occupied by the player, enemy, or any orb.
     * Cells are the grid squares inside the maze (walls live on edges between
     * cells), so every valid (row, col) is guaranteed inside the maze and never
     * inside a wall.
     */
    private void spawnFreezes() {
        int rows = maze.getRows();
        int cols = maze.getCols();
        int target = freezesForLevel(this.level);
        java.util.List<int[]> free = new java.util.ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (!isCellOccupied(r, c)) {
                    free.add(new int[] { r, c });
                }
            }
        }
        java.util.Collections.shuffle(free, rng);
        int n = Math.min(target, free.size());
        for (int i = 0; i < MAX_FREEZE_COUNT; i++) {
            if (i < n) {
                freezeRow[i] = free.get(i)[0];
                freezeCol[i] = free.get(i)[1];
                freezeAlive[i] = true;
            } else {
                freezeAlive[i] = false; // beyond this level's count / not enough cells
            }
        }
    }

    // ---- Keyboard input (KeyListener) -------------------------------------

    /*
     * Moves the character in the requested direction, one cell per step, but only
     * if no wall blocks an edge. While a freeze power-up is active the enemies are
     * stunned in place, so the player can safely move over their cells without
     * being caught.
     */
    private void movePlayer(int dr, int dc, int wallBit) {
        if (showingTitle || gameWon || gameLost || jumpingScare) {
            return; // title screen / game over / jumpscare: player is frozen
        }
        if (isPlayerStunned()) {
            return; // stunned by Foxy: the player cannot move for a few seconds
        }
        charFacing = angleFor(dr, dc); // turn to face the direction of travel
        int levelAtStart = level;
        if (maze.hasWall(charRow, charCol, wallBit)) {
            repaint(); // wall blocks this direction; no move
            return;
        }
        charRow += dr;
        charCol += dc;
        // Only the player picks up orbs and power-ups (the enemies do not)
        collectOrbs();
        collectFreeze();
        // A level change or win repositioned the player; stop this keypress
        if (gameWon || level != levelAtStart) {
            repaint();
            return;
        }
        // Contact with an enemy triggers a jumpscare and then costs a life,
        // unless the enemies are currently frozen (then no catch happens).
        if (!isFrozen()) {
            if (enemyRow == charRow && enemyCol == charCol) {
                resetPositions(0); // Freddy caught the player
            } else if (bonnieActive && bonnieRow == charRow && bonnieCol == charCol) {
                resetPositions(1); // Bonnie caught the player
            } else if (foxyActive && !isFoxyCoolingDown()
                    && foxyRow == charRow && foxyCol == charCol) {
                resetPositions(2); // Foxy caught the player -> stun (no life lost)
            }
        }
        repaint();
    }

    // True while the freeze power-up is still within its active time window
    private boolean isFrozen() {
        return System.currentTimeMillis() < freezeUntilMs;
    }

    /*
     * If the player is standing on an alive freeze power-up, consume it and start
     * a fresh FREEZE_DURATION_MS window that stuns all the enemies (re-picking up
     * simply refreshes the timer).
     */
    private void collectFreeze() {
        for (int i = 0; i < MAX_FREEZE_COUNT; i++) {
            if (freezeAlive[i] && freezeRow[i] == charRow && freezeCol[i] == charCol) {
                freezeAlive[i] = false;
                freezeUntilMs = System.currentTimeMillis() + FREEZE_DURATION_MS;
                break; // at most one power-up per cell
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
        for (int i = 0; i < MAX_ORB_COUNT; i++) {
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

    // Trigger a jumpscare if the enemy and player share a cell
    private void checkContact() {
        if (enemyRow == charRow && enemyCol == charCol) {
            resetPositions(0);
        }
    }

    /*
     * Moves the enemy one cell toward the player (same speed: one cell per the
     * player's step) and then checks for contact. If the enemy lands on the
     * player's cell (or they swap cells), the game ends and, for now, both
     * positions are reset to their spawn locations.
     */
    private void stepEnemy() {
        if (showingTitle || gameWon || gameLost || jumpingScare || isFrozen()) {
            return; // title screen / game over / jumpscare / freeze: enemy is stunned
        }
        int oldER = enemyRow;
        int oldEC = enemyCol;

        // Move one step along a shortest path to the player's current cell
        int[] next = maze.nextStepToward(enemyRow, enemyCol, charRow, charCol);
        enemyRow = next[0];
        enemyCol = next[1];
        // Turn to face the direction actually travelled this step
        enemyFacing = angleFor(enemyRow - oldER, enemyCol - oldEC);

        // Contact: enemy lands on the player, or the two swapped cells (the
        // player stepped into the enemy's old cell as the enemy left it).
        boolean sameCell = (enemyRow == charRow && enemyCol == charCol);
        boolean swapped = (oldER == charRow && oldEC == charCol);
        if (sameCell || swapped) {
            resetPositions(0); // Freddy caught the player
        }
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (showingTitle || jumpingScare) {
            return; // ignore keys on the title screen / during the jumpscare
        }
        if (gameLost || gameWon) {
            return; // ignore movement keys on the win/lose screens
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

        // While the jumpscare is playing, the catching enemy jitters violently;
        // everything else (maze, player, other enemy) stays perfectly still.
        double shakeX = 0.0;
        double shakeY = 0.0;
        if (jumpingScare) {
            double amp = Math.max(cw, ch) * 0.35;
            shakeX = (shakeRng.nextDouble() * 2.0 - 1.0) * amp;
            shakeY = (shakeRng.nextDouble() * 2.0 - 1.0) * amp;
        }

        // Position the character at the center of its current cell, then draw
        double cx = MARGIN + charCol * cw + cw / 2.0;
        double cy = HEADER_HEIGHT + charRow * ch + ch / 2.0;
        int radius = (int) (Math.min(cw, ch) * 0.32);
        character.setRadius(radius);
        character.setFacing(charFacing);
        character.draw(g2, cx, cy, getWidth(), getHeight());

        // Position the enemy at the center of its cell; aspect-fit it to the cell
        double ex = MARGIN + enemyCol * cw + cw / 2.0;
        double ey = HEADER_HEIGHT + enemyRow * ch + ch / 2.0;
        // Slightly inset so the sprite doesn't touch the walls
        int fitW = cw - WALL_STROKE;
        int fitH = ch - WALL_STROKE;
        enemy.setCellSize(fitW, fitH);
        enemy.setFacing(enemyFacing);
        // Only the enemy that actually caught the player plays the jumpscare;
        // the other one stays still. The catching enemy shows its animated
        // jumpscare GIF (aspect-fit to the cell) in place of its normal sprite;
        // if the GIF is unavailable, it falls back to the shake-and-lunge.
        if (jumpingScare && jumpscareEnemy == 0) {
            if (!drawScareGif(g2, freddyScare, ex, ey, cw, ch)) {
                enemy.setCellSize((int) (fitW * 1.6), (int) (fitH * 1.6));
                enemy.draw(g2, ex + shakeX, ey + shakeY, getWidth(), getHeight());
            }
        } else {
            enemy.draw(g2, ex, ey, getWidth(), getHeight());
        }

        // Draw Bonnie (from level 2 onward) at its cell center, aspect-fit to cell
        if (bonnieActive) {
            double bx = MARGIN + bonnieCol * cw + cw / 2.0;
            double by = HEADER_HEIGHT + bonnieRow * ch + ch / 2.0;
            bonnie.setCellSize(fitW, fitH);
            bonnie.setFacing(bonnieFacing);
            if (jumpingScare && jumpscareEnemy == 1) {
                if (!drawScareGif(g2, bonnieScare, bx, by, cw, ch)) {
                    bonnie.setCellSize((int) (fitW * 1.6), (int) (fitH * 1.6));
                    bonnie.draw(g2, bx + shakeX, by + shakeY, getWidth(), getHeight());
                }
            } else {
                bonnie.draw(g2, bx, by, getWidth(), getHeight());
            }
        }

        // Draw Foxy (final level only) at its cell center, aspect-fit to cell
        if (foxyActive) {
            double fx = MARGIN + foxyCol * cw + cw / 2.0;
            double fy = HEADER_HEIGHT + foxyRow * ch + ch / 2.0;
            foxy.setCellSize(fitW, fitH);
            foxy.setFacing(foxyFacing);
            if (jumpingScare && jumpscareEnemy == 2) {
                if (!drawScareGif(g2, foxyScare, fx, fy, cw, ch)) {
                    foxy.setCellSize((int) (fitW * 1.6), (int) (fitH * 1.6));
                    foxy.draw(g2, fx + shakeX, fy + shakeY, getWidth(), getHeight());
                }
            } else {
                foxy.draw(g2, fx, fy, getWidth(), getHeight());
            }
        }

        drawOrbs(g2, cw, ch);
        drawFreezes(g2, cw, ch);
        drawOrbCounter(g2);
        drawHearts(g2);
        drawStunIndicator(g2);
        drawFreezeIndicator(g2);

        if (gameWon) {
            drawWinOverlay(g2);
        }
        if (gameLost) {
            drawLoseOverlay(g2);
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
     * Draws the centered "You have lost!" message over the (frozen) maze once all
     * lives are gone. The Return-to-title button (a Swing component positioned by
     * doLayout) sits just below this text.
     */
    private void drawLoseOverlay(Graphics2D g2) {
        String text = "You have lost!";
        g2.setFont(getFont().deriveFont(Font.BOLD, 48f));
        FontMetrics fm = g2.getFontMetrics();
        int textW = fm.stringWidth(text);
        int textH = fm.getHeight();
        int x = (getWidth() - textW) / 2;
        int y = (int) (getHeight() * 0.50) + textH / 2;
        int pad = 20;

        // Semi-transparent panel behind the text so it stays readable over the maze
        g2.setColor(new Color(0, 0, 0, 190));
        g2.fillRoundRect(x - pad, y - fm.getAscent() - pad,
                textW + pad * 2, textH + pad * 2, 20, 20);
        g2.setColor(new Color(230, 70, 70)); // red to match the lose message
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
            "Grab a snowflake to freeze all enemies in place for 5 seconds.",
            "Avoid the animatronics: Freddy, Bonnie from level 2 onward,",
            "and Foxy on level 3. If Foxy catches you, you are stunned briefly.",
            "Press K to skip the current level."
        };
        int lineY = (int) (h * 0.46);
        int lineGap = lfm.getHeight() + 6;
        for (String line : lines) {
            g2.drawString(line, (w - lfm.stringWidth(line)) / 2, lineY);
            lineY += lineGap;
        }
    }

    // Draw every freeze power-up that has not yet been collected, in its cell
    private void drawFreezes(Graphics2D g2, int cw, int ch) {
        freezeSprite.setCellSize(cw - WALL_STROKE, ch - WALL_STROKE);
        for (int i = 0; i < MAX_FREEZE_COUNT; i++) {
            if (!freezeAlive[i]) {
                continue;
            }
            double bx = MARGIN + freezeCol[i] * cw + cw / 2.0;
            double by = HEADER_HEIGHT + freezeRow[i] * ch + ch / 2.0;
            freezeSprite.draw(g2, bx, by, getWidth(), getHeight());
        }
    }

    /*
     * Shows a countdown of how long the player is still stunned by Foxy. The box
     * sits in the top-right corner, directly under the orb counter.
     */
    private void drawStunIndicator(Graphics2D g2) {
        long remaining = playerStunUntilMs - System.currentTimeMillis();
        if (remaining <= 0) {
            return; // player not stunned
        }
        String text = "STUNNED " + String.format("%.1fs", remaining / 1000.0);
        g2.setFont(getFont().deriveFont(Font.BOLD, 18f));
        FontMetrics fm = g2.getFontMetrics();
        int textW = fm.stringWidth(text);
        int pad = 8;
        int boxW = textW + pad * 2;
        int boxH = fm.getHeight() + pad;
        int boxX = getWidth() - boxW - 10;
        int boxY = 50; // directly under the orb counter box

        g2.setColor(new Color(150, 0, 0, 200));
        g2.fillRoundRect(boxX, boxY, boxW, boxH, 12, 12);
        g2.setColor(Color.WHITE);
        g2.drawString(text, boxX + pad, boxY + pad + fm.getAscent());
    }

    /*
     * Shows an active-freeze indicator (with remaining seconds) in the header
     * band, to the LEFT of the stun timer, so it never overlaps the maze.
     */
    private void drawFreezeIndicator(Graphics2D g2) {
        long remaining = freezeUntilMs - System.currentTimeMillis();
        if (remaining <= 0) {
            return; // freeze not active
        }
        String text = "FREEZE " + String.format("%.1fs", remaining / 1000.0);
        g2.setFont(getFont().deriveFont(Font.BOLD, 18f));
        FontMetrics fm = g2.getFontMetrics();
        int textW = fm.stringWidth(text);
        int pad = 8;
        int boxW = textW + pad * 2;
        int boxH = fm.getHeight() + pad;
        // Reserve space on the right for the stun timer and place this box to
        // its left, on the same row (inside the header band, not the maze).
        int stunReserve = 180;
        int boxX = getWidth() - boxW - 10 - stunReserve;
        int boxY = 50;

        g2.setColor(new Color(0, 60, 160, 200));
        g2.fillRoundRect(boxX, boxY, boxW, boxH, 12, 12);
        g2.setColor(Color.WHITE);
        g2.drawString(text, boxX + pad, boxY + pad + fm.getAscent());
    }

    // Draw every orb that has not yet been collected, centered in its cell
    private void drawOrbs(Graphics2D g2, int cw, int ch) {
        orbSprite.setCellSize(cw - WALL_STROKE, ch - WALL_STROKE);
        for (int i = 0; i < MAX_ORB_COUNT; i++) {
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
