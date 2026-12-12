import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.ArrayList;
import javax.swing.*;

/**
 * GamePanel class
 * The Swing view/controller for the maze game. It owns rendering (the maze,
 * sprites, HUD, overlays) and the input/timer glue, but all gameplay rules live
 * in the pure, Swing-free {@link GameState} model, which this panel delegates
 * to. Because the rules are shared, they can be unit-tested directly on a
 * GameState instance without ever opening a window.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */
class GamePanel extends JPanel implements KeyListener {

    // The gameplay model (all state + rules) this view renders and drives
    private final GameState state;
    // The maze layout (shortcut to state.maze())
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
    // Button on the title screen that starts (or restarts) the game
    private JButton startButton;
    // Button shown on the win/lose screen that returns the player to the title
    private JButton titleButton;
    // Button shown on the win screen that restarts a fresh game from level 1
    private JButton playAgainButton;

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

    // Orb / freeze sprites (one shared instance renders each cell's item)
    private final Orb orbSprite = new Orb();
    private final FreezePower freezeSprite = new FreezePower();

    // How long (ms) the enemy shakes on screen when it catches the player before
    // the game continues (losing a life / respawning).
    private static final int JUMPSCARE_MS = 500;
    // Animated jumpscare GIFs (loaded as Image so drawImage with an observer plays
    // their frames). Null if a file could not be loaded; the shake is the fallback.
    private final java.awt.Image freddyScare;
    private final java.awt.Image bonnieScare;
    private final java.awt.Image foxyScare;
    // One-shot Swing timer that ends the jumpscare after JUMPSCARE_MS.
    private javax.swing.Timer jumpscareTimer;
    // Mirrors whether a jumpscare is currently in progress so the view knows to
    // (re)start the one-shot timer exactly when the model enters the scare state.
    private boolean scareActive = false;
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

    public GamePanel(Color color, Maze maze) {
        this.maze = maze;
        this.state = new GameState(maze);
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

        // Seed the model with an initial enemy/orb/freeze layout for the title
        // screen background (overridden again by startGame/startLevel).
        state.spawnEnemy();
        state.spawnOrbs();
        state.spawnFreezes();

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

        // Play-again button lives below the title button on the win screen and
        // restarts a fresh game from level 1 (same action as the Restart button).
        playAgainButton = new JButton("Play Again");
        playAgainButton.setFocusable(false);
        playAgainButton.addActionListener(e -> resetGame());
        add(playAgainButton);

        // Begin on the title screen
        updateButtonVisibility();

        // Handle keyboard input: arrow keys and WASD move the player one cell
        addKeyListener(this);

        // The enemy moves on its own, one cell every 500 ms, independent of input
        new Timer(ENEMY_MOVE_MS, e -> {
            state.stepEnemy();
            syncScareTimer();
            repaint();
        }).start();

        // Bonnie moves on its own, one wall-phasing cell every 1000 ms (level 2+)
        new Timer(BONNIE_MOVE_MS, e -> {
            state.stepBonnie();
            syncScareTimer();
            repaint();
        }).start();

        // Foxy moves on its own, one cell every 250 ms (final level only)
        new Timer(FOXY_MOVE_MS, e -> {
            state.stepFoxy();
            syncScareTimer();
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
     * Keeps the view's one-shot jumpscare timer in sync with the model's scare
     * flag: when the model transitions into a jumpscare (a fresh catch), start the
     * timer; the model's endJumpscare() clears the flag on the next fire.
     */
    private void syncScareTimer() {
        if (state.jumpingScare() && !scareActive) {
            scareActive = true;
            jumpscareTimer.restart();
        } else if (!state.jumpingScare()) {
            scareActive = false;
        }
    }

    // Stop any pending jumpscare and clear the scare mirror (used on restarts)
    private void cancelScare() {
        if (jumpscareTimer != null) {
            jumpscareTimer.stop();
        }
        scareActive = false;
    }

    /*
     * Restores the game to level 1's initial state: player and enemy back at
     * spawn, all orbs and freezes re-scattered, counters and timers reset, and the
     * win/lose overlays cleared.
     */
    private void resetGame() {
        cancelScare();
        state.resetGame();
        updateButtonVisibility();
        // Keep arrow keys working after the button steals focus on click
        requestFocusInWindow();
        repaint();
    }

    /*
     * Runs after the jumpscare shake has played: let the model apply the
     * consequence (lose a life / respawn / game over, or Foxy's stun + cooldown),
     * then refresh the overlay buttons.
     */
    private void endJumpscare() {
        cancelScare();
        state.endJumpscare();
        updateButtonVisibility();
        repaint();
    }

    /*
     * Pressing K skips the current level: it advances to the next one, or, if the
     * player is already on the final level, shows the victory screen.
     */
    private void skipLevel() {
        cancelScare();
        state.skipLevel();
        updateButtonVisibility();
        repaint();
    }

    /*
     * Returns the game to the title screen: the maze and all entities are hidden
     * and frozen until the player presses Start.
     */
    private void showTitle() {
        cancelScare();
        state.showTitle();
        updateButtonVisibility();
        repaint();
    }

    /*
     * Starts (or restarts) a fresh run from level 1 and leaves the title screen.
     */
    private void startGame() {
        cancelScare();
        state.startGame();
        updateButtonVisibility();
        requestFocusInWindow();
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
        // Center the Play-again button just below the Return-to-title button
        if (playAgainButton != null) {
            Dimension pref = playAgainButton.getPreferredSize();
            int bx = (getWidth() - pref.width) / 2;
            int by = (int) (getHeight() * 0.70);
            playAgainButton.setBounds(bx, by, pref.width, pref.height);
        }
    }

    /*
     * Keeps the overlay buttons in sync with the current screen: Start shows on
     * the title screen, the Return-to-title button on the win/lose screens, and
     * the in-game Restart button only while actively playing.
     */
    private void updateButtonVisibility() {
        boolean showingTitle = state.showingTitle();
        if (startButton != null) {
            startButton.setVisible(showingTitle);
        }
        if (titleButton != null) {
            titleButton.setVisible(!showingTitle && (state.gameWon() || state.gameLost()));
        }
        // The Play-again button appears after a win (skipping the final level or
        // collecting every orb on it) and after a loss (all three lives gone).
        if (playAgainButton != null) {
            playAgainButton.setVisible(
                    !showingTitle && (state.gameWon() || state.gameLost()));
        }
        if (restartButton != null) {
            restartButton.setVisible(state.isPlaying());
        }
    }

    // ---- Keyboard input (KeyListener) -------------------------------------

    /*
     * Maps arrow keys / WASD to a one-cell move in the given direction (delegated
     * to the model) and K to skip the current level.
     */
    @Override
    public void keyPressed(KeyEvent e) {
        boolean moved = false;
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP:
            case KeyEvent.VK_W:
                moved = state.movePlayer(-1, 0, Maze.wallN());
                break;
            case KeyEvent.VK_DOWN:
            case KeyEvent.VK_S:
                moved = state.movePlayer(1, 0, Maze.wallS());
                break;
            case KeyEvent.VK_LEFT:
            case KeyEvent.VK_A:
                moved = state.movePlayer(0, -1, Maze.wallW());
                break;
            case KeyEvent.VK_RIGHT:
            case KeyEvent.VK_D:
                moved = state.movePlayer(0, 1, Maze.wallE());
                break;
            case KeyEvent.VK_K:
                skipLevel();
                return;
            default:
                return; // ignore other keys
        }
        if (moved) {
            // Kick off the player's walk cycle so the legs animate over this step.
            character.startWalk();
            syncScareTimer();
            // A move can end the level or win the game, so refresh the overlay
            // buttons (e.g. reveal the Return-to-title button on victory).
            updateButtonVisibility();
        }
        repaint();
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

        if (state.showingTitle()) {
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
        boolean jumping = state.jumpingScare();
        int scaring = state.jumpscareEnemy();
        if (jumping) {
            double amp = Math.max(cw, ch) * 0.35;
            shakeX = (shakeRng.nextDouble() * 2.0 - 1.0) * amp;
            shakeY = (shakeRng.nextDouble() * 2.0 - 1.0) * amp;
        }

        // Position the character at the center of its current cell, then draw
        double cx = MARGIN + state.charCol() * cw + cw / 2.0;
        double cy = HEADER_HEIGHT + state.charRow() * ch + ch / 2.0;
        int radius = (int) (Math.min(cw, ch) * 0.32);
        character.setRadius(radius);
        character.setFacing(state.charFacing());
        character.draw(g2, cx, cy, getWidth(), getHeight());

        // Position the enemy at the center of its cell; aspect-fit it to the cell
        double ex = MARGIN + state.enemyCol() * cw + cw / 2.0;
        double ey = HEADER_HEIGHT + state.enemyRow() * ch + ch / 2.0;
        // Slightly inset so the sprite doesn't touch the walls
        int fitW = cw - WALL_STROKE;
        int fitH = ch - WALL_STROKE;
        enemy.setCellSize(fitW, fitH);
        enemy.setFacing(state.enemyFacing());
        // Only the enemy that actually caught the player plays the jumpscare;
        // the other one stays still. The catching enemy shows its animated
        // jumpscare GIF (aspect-fit to the cell) in place of its normal sprite;
        // if the GIF is unavailable, it falls back to the shake-and-lunge.
        if (jumping && scaring == 0) {
            if (!drawScareGif(g2, freddyScare, ex, ey, cw, ch)) {
                enemy.setCellSize((int) (fitW * 1.6), (int) (fitH * 1.6));
                enemy.draw(g2, ex + shakeX, ey + shakeY, getWidth(), getHeight());
            }
        } else {
            enemy.draw(g2, ex, ey, getWidth(), getHeight());
        }

        // Draw Bonnie (from level 2 onward) at its cell center, aspect-fit to cell
        if (state.bonnieActive()) {
            double bx = MARGIN + state.bonnieCol() * cw + cw / 2.0;
            double by = HEADER_HEIGHT + state.bonnieRow() * ch + ch / 2.0;
            bonnie.setCellSize(fitW, fitH);
            bonnie.setFacing(state.bonnieFacing());
            if (jumping && scaring == 1) {
                if (!drawScareGif(g2, bonnieScare, bx, by, cw, ch)) {
                    bonnie.setCellSize((int) (fitW * 1.6), (int) (fitH * 1.6));
                    bonnie.draw(g2, bx + shakeX, by + shakeY, getWidth(), getHeight());
                }
            } else {
                bonnie.draw(g2, bx, by, getWidth(), getHeight());
            }
        }

        // Draw Foxy (final level only) at its cell center, aspect-fit to cell
        if (state.foxyActive()) {
            double fx = MARGIN + state.foxyCol() * cw + cw / 2.0;
            double fy = HEADER_HEIGHT + state.foxyRow() * ch + ch / 2.0;
            foxy.setCellSize(fitW, fitH);
            foxy.setFacing(state.foxyFacing());
            if (jumping && scaring == 2) {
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

        if (state.gameWon()) {
            drawWinOverlay(g2);
        }
        if (state.gameLost()) {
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
        g2.setFont(getFont().deriveFont(Font.BOLD, 50f));
        FontMetrics tfm = g2.getFontMetrics();
        String title = "Animatronic Maze";
        g2.drawString(title, (w - tfm.stringWidth(title)) / 2, (int) (h * 0.18));

        // Controls information
        g2.setColor(Color.WHITE);
        g2.setFont(getFont().deriveFont(Font.BOLD, 22f));
        FontMetrics cfm = g2.getFontMetrics();
        String heading = "How to play";
        g2.drawString(heading, (w - cfm.stringWidth(heading)) / 2, (int) (h * 0.29));

        g2.setFont(getFont().deriveFont(Font.PLAIN, 16f));
        FontMetrics lfm = g2.getFontMetrics();
        String[] lines = {
            "Move with the arrow keys or W, A, S, and D.",
            "Collect all the orbs to clear the maze. Press K to skip a level.",
            "You have 3 lives in total; the game ends when you lose all 3.",
            "Freddy and Bonnie each take one life when they catch you.",
            "Foxy stuns you for 3 seconds when he catches you (no life lost).",
            "Freddy is on every level, Bonnie from level 2, Foxy on level 3.",
            "Bonnie is the only enemy that can pass straight through walls.",
            "Grab a snowflake to freeze all enemies in place for 7 seconds."
        };
        int lineGap = lfm.getHeight() + 4;
        // Centre the block of instructions in the band between the heading and the
        // Start button (which doLayout pins at h * 0.80) so it always fits.
        int bandTop = (int) (h * 0.33);
        int bandBottom = (int) (h * 0.78);
        int blockH = lines.length * lineGap;
        int lineY = bandTop + Math.max(lfm.getAscent(), (bandBottom - bandTop - blockH) / 2)
                + lfm.getAscent();
        for (String line : lines) {
            g2.drawString(line, (w - lfm.stringWidth(line)) / 2, lineY);
            lineY += lineGap;
        }
    }

    // Draw every freeze power-up that has not yet been collected, in its cell
    private void drawFreezes(Graphics2D g2, int cw, int ch) {
        freezeSprite.setCellSize(cw - WALL_STROKE, ch - WALL_STROKE);
        for (int i = 0; i < state.freezeCount(); i++) {
            if (!state.freezeAlive(i)) {
                continue;
            }
            double bx = MARGIN + state.freezeCol(i) * cw + cw / 2.0;
            double by = HEADER_HEIGHT + state.freezeRow(i) * ch + ch / 2.0;
            freezeSprite.draw(g2, bx, by, getWidth(), getHeight());
        }
    }

    /*
     * Shows a countdown of how long the player is still stunned by Foxy. The box
     * sits in the top-right corner, directly under the orb counter.
     */
    private void drawStunIndicator(Graphics2D g2) {
        long remaining = state.stunRemainingMs();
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
        long remaining = state.freezeRemainingMs();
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
        for (int i = 0; i < state.orbCount(); i++) {
            if (!state.orbAlive(i)) {
                continue;
            }
            double ox = MARGIN + state.orbCol(i) * cw + cw / 2.0;
            double oy = HEADER_HEIGHT + state.orbRow(i) * ch + ch / 2.0;
            orbSprite.draw(g2, ox, oy, getWidth(), getHeight());
        }
    }

    // Draw the remaining-orb counter in the top-right corner of the panel
    private void drawOrbCounter(Graphics2D g2) {
        String text = "Level " + state.level() + "  Orbs: " + state.orbsRemaining();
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
        int lives = state.lives();

        for (int i = 0; i < GameState.TOTAL_LIVES; i++) {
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
                if (r == rows -1 && maze.hasWall(r, c, Maze.wallS())) {
                    g2.drawLine(x, y + ch, x + cw, y + ch);
                }
            }
        }
    }
}
