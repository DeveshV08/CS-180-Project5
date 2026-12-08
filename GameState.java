import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.LongSupplier;

/**
 * GameState class
 *
 * A pure, Swing/AWT-free model of all the gameplay rules: player movement and
 * wall collision, orb/collectible pickup, level progression, winning and
 * losing, the freeze power-up, and Foxy's contact stun + chase cooldown. The
 * {@link GamePanel} view delegates to an instance of this class so that the
 * rendering/keyboard/timer glue stays separate from the rules. Because this
 * class touches neither {@code javax.swing} nor {@code java.awt} (apart from
 * plain math) and accepts an injectable clock, the rules can be unit-tested
 * directly without ever opening a window or relying on real wall-clock time.
 *
 * The clock is supplied via {@link #setClock(LongSupplier)}; it defaults to
 * {@link System#currentTimeMillis()}. Tests install a fake clock so the timed
 * stun/cooldown windows become deterministic.
 *
 * @author Purdue CS
 */
class GameState {

    // ---- Level / life tuning (shared by the view too) ---------------------

    // Number of levels; winning the final level ends the game
    static final int FINAL_LEVEL = 3;
    // Total player lives across the whole game (not per level)
    static final int TOTAL_LIVES = 3;
    // Maximum orbs in any level; the per-level active count is orbsForLevel().
    static final int MAX_ORB_COUNT = 100;
    // Maximum freeze power-ups in any level; per-level count is freezesForLevel().
    static final int MAX_FREEZE_COUNT = 3;
    // Cell where the character starts (top-left corner)
    static final int PLAYER_START_ROW = 0;
    static final int PLAYER_START_COL = 0;
    // How long (ms) a collected freeze stuns all the enemies
    static final long FREEZE_DURATION_MS = 5000;
    // How long (ms) the player is stunned after Foxy catches them
    static final long FOXY_PLAYER_STUN_MS = 3000;
    // How long (ms) Foxy is unable to chase after catching the player
    static final long FOXY_COOLDOWN_MS = 10000;

    // ---- Model state ------------------------------------------------------

    private final Maze maze;

    private int level = 1;
    private int lives = TOTAL_LIVES;

    private int charRow = PLAYER_START_ROW;
    private int charCol = PLAYER_START_COL;
    private double charFacing = 0.0;

    private int enemyRow = 0;
    private int enemyCol = 0;
    private double enemyFacing = 0.0;

    private int bonnieRow = 0;
    private int bonnieCol = 0;
    private boolean bonnieActive = false;
    private double bonnieFacing = 0.0;

    private int foxyRow = 0;
    private int foxyCol = 0;
    private boolean foxyActive = false;
    private double foxyFacing = 0.0;

    // Wall-clock time (ms) until which Foxy is on cooldown and cannot chase
    private long foxyCooldownUntilMs = 0L;
    // Wall-clock time (ms) until which the player is stunned and cannot move
    private long playerStunUntilMs = 0L;

    // Remaining orbs to collect in the current level (counts down to 0)
    private int orbsRemaining = 0;
    // Parallel arrays: orb i lives at (orbRow[i], orbCol[i]) while orbAlive[i].
    private final int[] orbRow = new int[MAX_ORB_COUNT];
    private final int[] orbCol = new int[MAX_ORB_COUNT];
    private final boolean[] orbAlive = new boolean[MAX_ORB_COUNT];

    // Parallel arrays for the freeze power-ups
    private final int[] freezeRow = new int[MAX_FREEZE_COUNT];
    private final int[] freezeCol = new int[MAX_FREEZE_COUNT];
    private final boolean[] freezeAlive = new boolean[MAX_FREEZE_COUNT];
    // Wall-clock time (ms) until which the enemies are frozen in place (0 = none)
    private long freezeUntilMs = 0L;

    private boolean gameWon = false;
    private boolean gameLost = false;
    private boolean showingTitle = true;

    // True while a jumpscare is playing (all timers and input are frozen)
    private boolean jumpingScare = false;
    // Which enemy is playing the jumpscare: 0 = Freddy, 1 = Bonnie, 2 = Foxy
    private int jumpscareEnemy = 0;

    // Seeded from the clock so placement differs on every run; tests may reseed.
    private Random rng = new Random(System.nanoTime());

    // Injectable clock (defaults to real wall time).
    private LongSupplier clock = System::currentTimeMillis;

    public GameState(Maze maze) {
        this.maze = maze;
    }

    // ---- Clock ------------------------------------------------------------

    public void setClock(LongSupplier clock) {
        this.clock = (clock != null) ? clock : System::currentTimeMillis;
    }

    private long now() {
        return clock.getAsLong();
    }

    // ---- Level / count helpers -------------------------------------------

    /*
     * Number of orbs to scatter for a given level: 70 in the first two levels and
     * the full 100 in the final (third) level.
     */
    static int orbsForLevel(int lvl) {
        return lvl >= FINAL_LEVEL ? 100 : 70;
    }

    /*
     * Number of freeze power-ups to scatter for a given level: 3 in the first two
     * levels and only 1 in the final (third) level.
     */
    static int freezesForLevel(int lvl) {
        return lvl >= FINAL_LEVEL ? 1 : 3;
    }

    // Converts a (dr, dc) step into a clockwise facing angle in degrees, assuming
    // the sprite's upright pose faces up.
    static double angleFor(int dr, int dc) {
        if (dr == 0 && dc == 0) {
            return 0.0;
        }
        return Math.toDegrees(Math.atan2(-dc, dr));
    }

    // ---- High-level flow --------------------------------------------------

    // True while the game is actively being played (not title/win/lose)
    public boolean isPlaying() {
        return !showingTitle && !gameWon && !gameLost;
    }

    /*
     * Returns the game to the title screen: everything is hidden and frozen until
     * the player presses Start.
     */
    public void showTitle() {
        showingTitle = true;
        gameWon = false;
        gameLost = false;
    }

    /*
     * Starts (or restarts) a fresh run from level 1 and leaves the title screen.
     */
    public void startGame() {
        showingTitle = false;
        gameLost = false;
        lives = TOTAL_LIVES;
        startLevel(1);
    }

    /*
     * Restores the level to its initial state: player and enemy back at spawn,
     * all orbs and freezes re-scattered, counters and timers reset.
     */
    public void resetGame() {
        lives = TOTAL_LIVES;
        startLevel(1);
    }

    /*
     * Pressing K skips the current level: advance to the next, or, if already on
     * the final level, show the victory screen. No-op once the game is won.
     */
    public void skipLevel() {
        if (gameWon) {
            return;
        }
        if (level < FINAL_LEVEL) {
            startLevel(level + 1);
        } else {
            gameWon = true;
        }
    }

    /*
     * Sets up a fresh play of the given level: same maze layout, but the player,
     * enemy, and all orbs/freezes are reset and re-scattered. Bonnie joins from
     * level 2 onward; Foxy only on the final level. The win/lose overlays are
     * cleared.
     */
    public void startLevel(int lvl) {
        this.level = lvl;
        charRow = PLAYER_START_ROW;
        charCol = PLAYER_START_COL;
        gameWon = false;
        gameLost = false;
        // Cancel any pending jumpscare so a restart/start cannot be followed by a
        // stray life-loss when its timer fires.
        jumpingScare = false;
        freezeUntilMs = 0L;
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
    }

    /*
     * Returns the player to the current level's start and re-spawns the enemies
     * (so the player is not instantly caught again) WITHOUT touching the orb or
     * power-up layout, which persists across lives within a run.
     */
    public void respawnPlayer() {
        charRow = PLAYER_START_ROW;
        charCol = PLAYER_START_COL;
        spawnEnemy();
        if (bonnieActive) {
            spawnBonnie();
        }
        if (foxyActive) {
            spawnFoxy();
        }
    }

    // ---- Enemy contact / jumpscare ---------------------------------------

    /*
     * Called when an enemy catches the player. Freezes the screen for a brief
     * jumpscare on the catching enemy (0 = Freddy, 1 = Bonnie, 2 = Foxy). The real
     * consequence is applied by endJumpscare(). Returns true if this newly started
     * a jumpscare (so the view knows to (re)start its one-shot timer); returns
     * false if a jumpscare was already playing.
     */
    public boolean resetPositions(int whichEnemy) {
        if (jumpingScare) {
            return false; // already shaking; ignore repeat contacts
        }
        jumpingScare = true;
        jumpscareEnemy = whichEnemy;
        return true;
    }

    /*
     * Runs after the jumpscare shake has played. If Foxy was the catcher the
     * player is simply stunned for FOXY_PLAYER_STUN_MS and Foxy is put on a
     * FOXY_COOLDOWN_MS chase cooldown (no life is lost). Otherwise (Freddy or
     * Bonnie) the player loses one life: with lives remaining they return to the
     * current level's start (items untouched); only after all lives are lost does
     * the game end.
     */
    public void endJumpscare() {
        jumpingScare = false;
        if (jumpscareEnemy == 2) {
            // Foxy: no life lost. Stun the player and rest Foxy for a while.
            playerStunUntilMs = now() + FOXY_PLAYER_STUN_MS;
            foxyCooldownUntilMs = now() + FOXY_COOLDOWN_MS;
            return;
        }
        // Caught by Freddy or Bonnie: the player effectively dies, so any
        // lingering Foxy stun is cleared along with the life loss.
        playerStunUntilMs = 0L;
        lives--;
        if (lives <= 0) {
            lives = 0;
            gameLost = true;
        } else {
            respawnPlayer();
        }
    }

    // ---- Time-window queries ---------------------------------------------

    // True while the freeze power-up is still within its active time window
    public boolean isFrozen() {
        return now() < freezeUntilMs;
    }

    // True while the player is stunned by Foxy and cannot move
    public boolean isPlayerStunned() {
        return now() < playerStunUntilMs;
    }

    // True while Foxy is on its post-catch chase cooldown and cannot move
    public boolean isFoxyCoolingDown() {
        return now() < foxyCooldownUntilMs;
    }

    // Milliseconds left on the freeze window (<= 0 when not active); HUD helper
    public long freezeRemainingMs() {
        return freezeUntilMs - now();
    }

    // Milliseconds left on the player's Foxy stun (<= 0 when not stunned); HUD helper
    public long stunRemainingMs() {
        return playerStunUntilMs - now();
    }

    // ---- Spawning ---------------------------------------------------------

    /*
     * Places the enemy at the maze cell that is furthest (shortest-path) from the
     * player's current position, so it always spawns on the opposite end.
     */
    public void spawnEnemy() {
        int[] far = maze.furthestCellFrom(charRow, charCol);
        this.enemyRow = far[0];
        this.enemyCol = far[1];
    }

    /*
     * Places Bonnie at the top-right corner cell. Bonnie only appears from level 2
     * onward.
     */
    public void spawnBonnie() {
        this.bonnieRow = 0;
        this.bonnieCol = maze.getCols() - 1;
    }

    /*
     * Places Foxy at the bottom-left corner cell. Foxy only appears on the final
     * level. Its chase cooldown is cleared so it begins chasing immediately.
     */
    public void spawnFoxy() {
        this.foxyRow = maze.getRows() - 1;
        this.foxyCol = 0;
        this.foxyCooldownUntilMs = 0L;
    }

    /*
     * Places this level's orbs in randomly chosen, distinct maze cells (kept off
     * the player's start cell). Walls live on the edges between cells, so any
     * valid (row, col) is guaranteed to be inside the maze.
     */
    public void spawnOrbs() {
        int rows = maze.getRows();
        int cols = maze.getCols();
        int target = orbsForLevel(this.level);
        List<int[]> cells = new ArrayList<>();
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
                orbAlive[i] = false;
            }
        }
        this.orbsRemaining = n;
    }

    /*
     * Places this level's freeze power-ups in randomly chosen, distinct in-bounds
     * cells that are not occupied by the player, an enemy, or any orb.
     */
    public void spawnFreezes() {
        int rows = maze.getRows();
        int cols = maze.getCols();
        int target = freezesForLevel(this.level);
        List<int[]> free = new ArrayList<>();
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
                freezeAlive[i] = false;
            }
        }
    }

    /*
     * True if the given cell is currently occupied by the player, an enemy, or a
     * still-alive orb. Used so freezes never spawn on top of another sprite.
     */
    public boolean isCellOccupied(int r, int c) {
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

    // ---- Player movement & pickup ----------------------------------------

    /*
     * Moves the character one cell in the requested direction, but only if no wall
     * blocks that edge and the player is not frozen by a Foxy stun. On arrival the
     * player collects any orb/freeze in the cell; contact with an un-frozen enemy
     * triggers a jumpscare. Returns true if the player actually moved.
     */
    public boolean movePlayer(int dr, int dc, int wallBit) {
        if (showingTitle || gameWon || gameLost || jumpingScare) {
            return false; // title screen / game over / jumpscare: player is frozen
        }
        if (isPlayerStunned()) {
            return false; // stunned by Foxy: the player cannot move for a few seconds
        }
        charFacing = angleFor(dr, dc); // turn to face the direction of travel
        int levelAtStart = level;
        if (maze.hasWall(charRow, charCol, wallBit)) {
            return false; // wall blocks this direction; no move
        }
        charRow += dr;
        charCol += dc;
        // Only the player picks up orbs and power-ups (the enemies do not)
        collectOrbs();
        collectFreeze();
        // A level change or win repositioned the player; stop this keypress
        if (gameWon || level != levelAtStart) {
            return true;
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
        return true;
    }

    /*
     * If the player is standing on an alive orb, remove it and decrement the
     * remaining counter; reaching zero advances the level or wins the game.
     */
    public void collectOrbs() {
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
                    }
                }
                break; // only one orb per cell, so one pickup per step
            }
        }
    }

    /*
     * If the player is standing on an alive freeze power-up, consume it and start
     * a fresh FREEZE_DURATION_MS window that stuns all the enemies.
     */
    public void collectFreeze() {
        for (int i = 0; i < MAX_FREEZE_COUNT; i++) {
            if (freezeAlive[i] && freezeRow[i] == charRow && freezeCol[i] == charCol) {
                freezeAlive[i] = false;
                freezeUntilMs = now() + FREEZE_DURATION_MS;
                break; // at most one power-up per cell
            }
        }
    }

    // ---- Enemy autonomous steps ------------------------------------------

    /*
     * Moves the enemy one cell toward the player along a shortest path, then
     * checks for contact. Stunned while the freeze power-up is active.
     */
    public void stepEnemy() {
        if (showingTitle || gameWon || gameLost || jumpingScare || isFrozen()) {
            return; // stunned (freeze): enemy cannot move/catch
        }
        int oldER = enemyRow;
        int oldEC = enemyCol;
        int[] next = maze.nextStepToward(enemyRow, enemyCol, charRow, charCol);
        enemyRow = next[0];
        enemyCol = next[1];
        enemyFacing = angleFor(enemyRow - oldER, enemyCol - oldEC);
        boolean sameCell = (enemyRow == charRow && enemyCol == charCol);
        boolean swapped = (oldER == charRow && oldEC == charCol);
        if (sameCell || swapped) {
            resetPositions(0); // Freddy caught the player
        }
    }

    /*
     * Moves Bonnie one cell toward the player. Unlike Freddy, Bonnie ignores the
     * maze walls (it phases through them) but is confined to the maze bounds.
     */
    public void stepBonnie() {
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
        if (Math.abs(charRow - bonnieRow) >= Math.abs(charCol - bonnieCol)) {
            if (!bonnieStep(dr, 0, rows, cols)) {
                bonnieStep(0, dc, rows, cols);
            }
        } else {
            if (!bonnieStep(0, dc, rows, cols)) {
                bonnieStep(dr, 0, rows, cols);
            }
        }
        bonnieFacing = angleFor(bonnieRow - oldBR, bonnieCol - oldBC);
        if (bonnieRow == charRow && bonnieCol == charCol) {
            resetPositions(1); // Bonnie caught the player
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
     * Moves Foxy one cell toward the player along a shortest path (it respects the
     * maze walls, like Freddy). Only on the board on the final level. It does not
     * move while frozen or on its post-catch cooldown. On contact it triggers a
     * jumpscare (the stun + cooldown are applied by endJumpscare()).
     */
    public void stepFoxy() {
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
        boolean sameCell = (foxyRow == charRow && foxyCol == charCol);
        boolean swapped = (oldFR == charRow && oldFC == charCol);
        if (sameCell || swapped) {
            resetPositions(2); // Foxy caught the player -> stun, no life lost
        }
    }

    // Trigger a jumpscare if the enemy and player share a cell
    public void checkContact() {
        if (enemyRow == charRow && enemyCol == charCol) {
            resetPositions(0);
        }
    }

    // ---- Test / view seeding helpers -------------------------------------

    // Reposition the player (used to set up deterministic test scenarios).
    public void setChar(int row, int col) {
        this.charRow = row;
        this.charCol = col;
    }

    public void setLives(int n) {
        this.lives = n;
    }

    public void setOrbsRemaining(int n) {
        this.orbsRemaining = n;
    }

    public void setEnemy(int row, int col) {
        this.enemyRow = row;
        this.enemyCol = col;
    }

    public void setBonnie(int row, int col, boolean active) {
        this.bonnieRow = row;
        this.bonnieCol = col;
        this.bonnieActive = active;
    }

    public void setFoxy(int row, int col, boolean active) {
        this.foxyRow = row;
        this.foxyCol = col;
        this.foxyActive = active;
    }

    public void setPlayerStunUntilMs(long t) {
        this.playerStunUntilMs = t;
    }

    public void setFoxyCooldownUntilMs(long t) {
        this.foxyCooldownUntilMs = t;
    }

    // Removes every orb from the board and resets the remaining counter to 0.
    public void clearOrbs() {
        for (int i = 0; i < MAX_ORB_COUNT; i++) {
            orbAlive[i] = false;
        }
        orbsRemaining = 0;
    }

    // Removes every freeze power-up from the board (no lingering freeze windows).
    public void clearFreezes() {
        for (int i = 0; i < MAX_FREEZE_COUNT; i++) {
            freezeAlive[i] = false;
        }
    }

    /*
     * Places a single orb in the first free slot at (row, col). Does not touch
     * orbsRemaining (the caller sets that), so tests can control the count
     * independently of how many orb sprites are present.
     */
    public void placeOrb(int row, int col) {
        for (int i = 0; i < MAX_ORB_COUNT; i++) {
            if (!orbAlive[i]) {
                orbRow[i] = row;
                orbCol[i] = col;
                orbAlive[i] = true;
                return;
            }
        }
    }

    public void seedRng(long seed) {
        this.rng = new Random(seed);
    }

    // ---- Read-only getters (for the view and tests) ----------------------

    public Maze maze() { return maze; }
    public int level() { return level; }
    public int lives() { return lives; }
    public int orbsRemaining() { return orbsRemaining; }

    public int charRow() { return charRow; }
    public int charCol() { return charCol; }
    public double charFacing() { return charFacing; }

    public int enemyRow() { return enemyRow; }
    public int enemyCol() { return enemyCol; }
    public double enemyFacing() { return enemyFacing; }

    public int bonnieRow() { return bonnieRow; }
    public int bonnieCol() { return bonnieCol; }
    public boolean bonnieActive() { return bonnieActive; }
    public double bonnieFacing() { return bonnieFacing; }

    public int foxyRow() { return foxyRow; }
    public int foxyCol() { return foxyCol; }
    public boolean foxyActive() { return foxyActive; }
    public double foxyFacing() { return foxyFacing; }

    public boolean gameWon() { return gameWon; }
    public boolean gameLost() { return gameLost; }
    public boolean showingTitle() { return showingTitle; }

    public boolean jumpingScare() { return jumpingScare; }
    public int jumpscareEnemy() { return jumpscareEnemy; }

    public int orbCount() { return MAX_ORB_COUNT; }
    public boolean orbAlive(int i) { return orbAlive[i]; }
    public int orbRow(int i) { return orbRow[i]; }
    public int orbCol(int i) { return orbCol[i]; }

    public int freezeCount() { return MAX_FREEZE_COUNT; }
    public boolean freezeAlive(int i) { return freezeAlive[i]; }
    public int freezeRow(int i) { return freezeRow[i]; }
    public int freezeCol(int i) { return freezeCol[i]; }
}
