import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/*
 * Headless unit tests for the game rules, exercised directly against the pure
 * GameState model (no Swing window is ever created). A mutable clock is
 * installed where the rules depend on time so the stun/cooldown boundaries can
 * be checked exactly (2,999 ms vs 3,000 ms, and 9,999 ms vs 10,000 ms).
 */
class GameLogicTest {

    // Wall-bit constants for the four cardinal directions, paired with deltas.
    // Index order: NORTH, SOUTH, WEST, EAST.
    private static final int[][] DIRS = {
        { -1, 0, Maze.wallN() }, // up
        { 1, 0, Maze.wallS() },  // down
        { 0, -1, Maze.wallW() }, // left
        { 0, 1, Maze.wallE() },  // right
    };

    // A freshly started, deterministic level-1 game with no orbs/freezes on the
    // board (so movement tests aren't disturbed by pickups or wins).
    private static GameState freshLevel1() {
        Maze maze = new Maze(12, 12, 12345L);
        GameState s = new GameState(maze);
        s.seedRng(1L);
        s.startGame();   // level 1, 3 lives, off the title screen
        s.clearOrbs();
        s.clearFreezes();
        return s;
    }

    // Advances the game to the final level (Foxy active), clearing items.
    private static GameState freshFinalLevel() {
        GameState s = freshLevel1();
        s.skipLevel(); // 1 -> 2
        s.skipLevel(); // 2 -> 3 (final; Foxy now active)
        s.clearOrbs();
        s.clearFreezes();
        return s;
    }

    // Returns the first open (no wall) direction out of (r, c) as {dr, dc, bit}.
    private static int[] openDir(Maze maze, int r, int c) {
        for (int[] d : DIRS) {
            if (!maze.hasWall(r, c, d[2])) {
                return d;
            }
        }
        throw new IllegalStateException("expected an open neighbour at " + r + "," + c);
    }

    // ---- Test 1: move into an open cell ----------------------------------
    @Test
    void moveIntoOpenCellMovesExactlyOneCell() {
        GameState s = freshLevel1();
        Maze maze = s.maze();
        int r0 = s.charRow();
        int c0 = s.charCol();
        int[] d = openDir(maze, r0, c0);

        boolean moved = s.movePlayer(d[0], d[1], d[2]);

        assertTrue(moved, "the move should succeed into an open cell");
        assertEquals(r0 + d[0], s.charRow(), "moved exactly one cell vertically");
        assertEquals(c0 + d[1], s.charCol(), "moved exactly one cell horizontally");
    }

    // ---- Test 2: try to move into a wall ---------------------------------
    @Test
    void moveIntoWallLeavesPlayerInPlace() {
        GameState s = freshLevel1();
        // The top-left corner always has an outer wall to the north.
        int r0 = s.charRow();
        int c0 = s.charCol();
        assertTrue(s.maze().hasWall(r0, c0, Maze.wallN()),
                "sanity: north edge of the start cell is a wall");

        boolean moved = s.movePlayer(-1, 0, Maze.wallN());

        assertFalse(moved, "a blocked move must report no movement");
        assertEquals(r0, s.charRow(), "player did not change row");
        assertEquals(c0, s.charCol(), "player did not change column");
    }

    // ---- Test 3: collect an orb exactly once -----------------------------
    @Test
    void collectingAnOrbDropsCountByOneAndDoesNotRepeat() {
        GameState s = freshLevel1();
        Maze maze = s.maze();
        int r0 = s.charRow();
        int c0 = s.charCol();
        int[] d = openDir(maze, r0, c0);
        int nr = r0 + d[0];
        int nc = c0 + d[1];

        // Two orbs remain; place exactly one on the open neighbour cell.
        s.setOrbsRemaining(2);
        s.placeOrb(nr, nc);

        // Walk onto the orb -> count drops by one.
        s.movePlayer(d[0], d[1], d[2]);
        assertEquals(1, s.orbsRemaining(), "collecting the orb dropped the count by one");

        // Leave the cell (step back toward the start, which is open in reverse)
        // then revisit the same cell: the count must stay the same (orb gone).
        int[] back = { -d[0], -d[1], (d[0] == -1) ? Maze.wallS() : (d[0] == 1 ? Maze.wallN()
                : (d[1] == -1 ? Maze.wallE() : Maze.wallW())) };
        s.movePlayer(back[0], back[1], back[2]);
        s.movePlayer(d[0], d[1], d[2]);
        assertEquals(1, s.orbsRemaining(),
                "revisiting an empty cell does not collect again");
    }

    // ---- Test 4: finishing level 1 advances to level 2 -------------------
    @Test
    void collectingLastOrbOnLevelOneStartsLevelTwo() {
        GameState s = freshLevel1();
        Maze maze = s.maze();
        int[] d = openDir(maze, s.charRow(), s.charCol());

        // Exactly one orb left, placed on the next cell.
        s.setOrbsRemaining(1);
        s.placeOrb(s.charRow() + d[0], s.charCol() + d[1]);

        s.movePlayer(d[0], d[1], d[2]);

        assertEquals(2, s.level(), "collecting the last orb advanced to level 2");
        assertFalse(s.gameWon(), "game is still in progress after level 1");
        assertFalse(s.gameLost(), "game is still in progress after level 1");
    }

    // ---- Test 5: collecting the last orb on level 3 wins the game --------
    @Test
    void collectingLastOrbOnFinalLevelWins() {
        GameState s = freshFinalLevel();
        assertEquals(3, s.level(), "sanity: we are on the final level");
        Maze maze = s.maze();
        int[] d = openDir(maze, s.charRow(), s.charCol());

        s.setOrbsRemaining(1);
        s.placeOrb(s.charRow() + d[0], s.charCol() + d[1]);

        s.movePlayer(d[0], d[1], d[2]);

        assertTrue(s.gameWon(), "clearing the final level wins the game");
        assertEquals(3, s.level(), "level stays on the final level when winning");
    }

    // ---- Test 6: surviving a hit (Freddy) costs one life -----------------
    @Test
    void freddyCatchCostsOneLifeAndPlayContinues() {
        GameState s = freshLevel1();
        Maze maze = s.maze();
        int[] d = openDir(maze, s.charRow(), s.charCol());
        // Put Freddy on the cell the player will step into.
        s.setEnemy(s.charRow() + d[0], s.charCol() + d[1]);

        s.movePlayer(d[0], d[1], d[2]); // contact -> jumpscare starts
        s.endJumpscare();               // resolve -> lose a life, respawn

        assertEquals(2, s.lives(), "Freddy's catch removed exactly one life");
        assertFalse(s.gameLost(), "play continues while lives remain");
    }

    // ---- Test 7: a Bonnie catch with one life left loses the game --------
    @Test
    void bonnieCatchWithOneLifeEndsTheGame() {
        GameState s = freshLevel1();
        s.skipLevel(); // reach level 2 so Bonnie is active
        s.clearOrbs();
        s.clearFreezes();
        s.setLives(1);
        Maze maze = s.maze();
        int[] d = openDir(maze, s.charRow(), s.charCol());
        // Put Bonnie on the cell the player will step into.
        s.setBonnie(s.charRow() + d[0], s.charCol() + d[1], true);

        s.movePlayer(d[0], d[1], d[2]); // contact -> jumpscare starts
        s.endJumpscare();               // resolve -> lose the last life

        assertEquals(0, s.lives(), "the last life was lost");
        assertTrue(s.gameLost(), "reaching zero lives ends the game");
    }

    // ---- Test 8: Foxy contact stuns (no life lost), move is blocked ------
    @Test
    void foxyCatchStunsPlayerWithoutLosingALife() {
        final long[] t = { 1000L };
        GameState s = freshFinalLevel();
        s.setClock(() -> t[0]);
        Maze maze = s.maze();
        int[] d = openDir(maze, s.charRow(), s.charCol());
        // Put Foxy on the cell the player will step into.
        s.setFoxy(s.charRow() + d[0], s.charCol() + d[1], true);

        s.movePlayer(d[0], d[1], d[2]); // contact -> jumpscare starts
        s.endJumpscare();               // resolve -> stun (no life change)

        assertEquals(3, s.lives(), "Foxy's catch must not cost a life");
        int stunRow = s.charRow();
        int stunCol = s.charCol();

        // Immediately try to move into an open cell -> blocked by the stun.
        int[] open = openDir(maze, stunRow, stunCol);
        s.movePlayer(open[0], open[1], open[2]);

        assertEquals(stunRow, s.charRow(), "stunned player cannot change row");
        assertEquals(stunCol, s.charCol(), "stunned player cannot change column");
        assertEquals(3, s.lives(), "still no life lost while stunned");
    }

    // ---- Test 9: the 3-second player stun boundary -----------------------
    @Test
    void playerStunBlocksUntilExactlyThreeSeconds() {
        final long base = 1000L;
        final long[] t = { base };
        GameState s = freshFinalLevel();
        s.setClock(() -> t[0]);
        Maze maze = s.maze();
        int[] d = openDir(maze, s.charRow(), s.charCol());
        s.setFoxy(s.charRow() + d[0], s.charCol() + d[1], true);

        s.movePlayer(d[0], d[1], d[2]); // Foxy catches the player at t = base
        s.endJumpscare();               // stun until base + 3000
        int r = s.charRow();
        int c = s.charCol();

        // At 2,999 ms the player is still stunned -> the move is blocked.
        t[0] = base + 2999L;
        int[] open = openDir(maze, r, c);
        assertFalse(s.movePlayer(open[0], open[1], open[2]),
                "at 2,999 ms the player is still stunned");
        assertEquals(r, s.charRow(), "row unchanged during stun");
        assertEquals(c, s.charCol(), "column unchanged during stun");

        // At 3,000 ms the stun has expired -> the same move now succeeds.
        t[0] = base + 3000L;
        assertTrue(s.movePlayer(open[0], open[1], open[2]),
                "at 3,000 ms the player can move again");
        assertTrue(s.charRow() != r || s.charCol() != c, "position changed after the stun");
    }

    // ---- Test 10: Foxy's 10-second cooldown boundary ---------------------
    @Test
    void foxyStaysRestingUntilExactlyTenSeconds() {
        final long base = 5000L;
        final long[] t = { base };
        GameState s = freshFinalLevel();
        s.setClock(() -> t[0]);
        Maze maze = s.maze();

        // Park the player in a corner and Foxy on a far cell with a clear path,
        // then put Foxy on a cooldown that ends at base + 10,000.
        s.setChar(0, 0);
        s.setFoxy(maze.getRows() - 1, maze.getCols() - 1, true);
        s.setFoxyCooldownUntilMs(base + 10_000L);
        s.setPlayerStunUntilMs(0L); // ensure the player state doesn't matter

        int fr0 = s.foxyRow();
        int fc0 = s.foxyCol();
        // Where Foxy *should* step toward the player once it can move.
        int[] expected = maze.nextStepToward(fr0, fc0, s.charRow(), s.charCol());

        // At 9,999 ms Foxy is resting -> the chase step does nothing.
        t[0] = base + 9999L;
        s.stepFoxy();
        assertEquals(fr0, s.foxyRow(), "Foxy stays on cooldown at 9,999 ms (row)");
        assertEquals(fc0, s.foxyCol(), "Foxy stays on cooldown at 9,999 ms (column)");

        // At 10,000 ms Foxy resumes chasing -> it steps toward the player.
        t[0] = base + 10_000L;
        s.stepFoxy();
        assertEquals(expected[0], s.foxyRow(), "Foxy stepped toward the player at 10,000 ms (row)");
        assertEquals(expected[1], s.foxyCol(), "Foxy stepped toward the player at 10,000 ms (column)");
    }
}
