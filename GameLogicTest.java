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

    // ---- Test 11: collecting a freeze stops enemies until exactly 7,000 ms ----
    @Test
    void freezePickupStopsActiveEnemiesUntilSevenSeconds() {
        final long base = 1000L;
        final long[] t = { base };
        // Reach the final level (all three enemies active) but KEEP the freeze
        // power-up that startLevel scattered, while removing orbs so a step can
        // never trip a win.
        GameState s = freshLevel1();
        s.skipLevel(); // -> level 2
        s.skipLevel(); // -> level 3 (Freddy, Bonnie, and Foxy all active)
        s.clearOrbs();
        s.setClock(() -> t[0]);
        Maze maze = s.maze();

        // Locate the freeze power-up on the board via the model's read-only getters.
        int fr = -1;
        int fc = -1;
        for (int i = 0; i < s.freezeCount(); i++) {
            if (s.freezeAlive(i)) {
                fr = s.freezeRow(i);
                fc = s.freezeCol(i);
                break;
            }
        }
        assertTrue(fr >= 0, "a freeze power-up should be on the board");

        // Stand the player on an open neighbour of the freeze and step onto it, so
        // the pickup happens through normal movement.
        int[] d = openDirInto(maze, fr, fc);
        s.setChar(fr - d[0], fc - d[1]);
        s.movePlayer(d[0], d[1], d[2]);

        assertEquals(fr, s.charRow(), "player stepped onto the freeze cell (row)");
        assertEquals(fc, s.charCol(), "player stepped onto the freeze cell (column)");
        assertTrue(s.isFrozen(), "the collected freeze is now active");

        // The player is NOT frozen by their own pickup -> they can still move.
        int beforeR = s.charRow();
        int beforeC = s.charCol();
        int[] go = openDir(maze, beforeR, beforeC);
        assertTrue(s.movePlayer(go[0], go[1], go[2]),
                "the player can still move while enemies are frozen");

        // Record each active enemy's position, then attempt a step at 6,999 ms.
        int er = s.enemyRow();
        int ec = s.enemyCol();
        int br = s.bonnieRow();
        int bc = s.bonnieCol();
        int xr = s.foxyRow();
        int xc = s.foxyCol();

        t[0] = base + 6999L;
        s.stepEnemy();
        s.stepBonnie();
        s.stepFoxy();
        assertEquals(er, s.enemyRow(), "Freddy stays put at 6,999 ms (row)");
        assertEquals(ec, s.enemyCol(), "Freddy stays put at 6,999 ms (column)");
        assertEquals(br, s.bonnieRow(), "Bonnie stays put at 6,999 ms (row)");
        assertEquals(bc, s.bonnieCol(), "Bonnie stays put at 6,999 ms (column)");
        assertEquals(xr, s.foxyRow(), "Foxy stays put at 6,999 ms (row)");
        assertEquals(xc, s.foxyCol(), "Foxy stays put at 6,999 ms (column)");

        // At exactly 7,000 ms the freeze has lapsed -> every enemy moves again.
        t[0] = base + 7000L;
        assertFalse(s.isFrozen(), "the freeze window has expired at 7,000 ms");
        s.stepEnemy();
        s.stepBonnie();
        s.stepFoxy();
        assertTrue(s.enemyRow() != er || s.enemyCol() != ec,
                "Freddy resumes chasing at 7,000 ms");
        assertTrue(s.bonnieRow() != br || s.bonnieCol() != bc,
                "Bonnie resumes chasing at 7,000 ms");
        assertTrue(s.foxyRow() != xr || s.foxyCol() != xc,
                "Foxy resumes chasing at 7,000 ms");
    }

    // ---- Test 12: Bonnie phases through an interior wall ---------------------
    @Test
    void bonnieCrossesAnInteriorWall() {
        GameState s = freshLevel1();
        s.skipLevel(); // -> level 2 so Bonnie is active
        s.clearOrbs();
        s.clearFreezes();
        Maze maze = s.maze();
        int rows = maze.getRows();
        int cols = maze.getCols();

        // Find an interior pair of horizontally adjacent cells separated by a wall,
        // keeping the whole setup at least one cell away from every outer edge.
        int r = -1;
        int c = -1;
        outer:
        for (int rr = 1; rr <= rows - 2; rr++) {
            for (int cc = 1; cc + 2 <= cols - 2; cc++) {
                if (maze.hasWall(rr, cc, Maze.wallE())) {
                    r = rr;
                    c = cc;
                    break outer;
                }
            }
        }
        assertTrue(r >= 0, "expected an interior east/west wall away from the border");

        // Player two cells to the right on the same row; Bonnie just past the wall.
        s.setChar(r, c + 2);
        s.setBonnie(r, c, true);

        // Confirm the wall the player would have to respect really is there.
        assertTrue(maze.hasWall(r, c, Maze.wallE()),
                "sanity: a wall separates Bonnie's cell from the next cell over");

        int bRow0 = s.bonnieRow();
        int bCol0 = s.bonnieCol();
        s.stepBonnie();

        // Bonnie ignores walls, so she should have crossed onto the next cell.
        assertEquals(bRow0, s.bonnieRow(), "Bonnie stayed on the same row");
        assertTrue(s.bonnieCol() != bCol0,
                "Bonnie moved across the interior wall toward the player");
        assertEquals(c + 1, s.bonnieCol(),
                "Bonnie crossed exactly the cell the wall blocked");
    }

    // ---- Test 13: restarting after a loss begins a fresh level-1 game --------
    @Test
    void restartAfterLossBeginsFreshGame() {
        GameState s = freshLevel1();
        s.skipLevel(); // -> level 2
        s.clearOrbs();
        s.clearFreezes();
        Maze maze = s.maze();

        // Lose the last life on level 2: one life, then a Freddy catch resolves.
        s.setLives(1);
        int[] d = openDir(maze, s.charRow(), s.charCol());
        s.setEnemy(s.charRow() + d[0], s.charCol() + d[1]);
        s.movePlayer(d[0], d[1], d[2]); // contact -> jumpscare
        s.endJumpscare();               // resolve -> last life lost
        assertTrue(s.gameLost(), "sanity: the game is in the lost state");
        assertEquals(0, s.lives(), "sanity: no lives remain after the loss");

        // Use the exact action the on-screen Restart button performs.
        s.resetGame();

        assertEquals(1, s.level(), "a fresh game starts on level 1");
        assertEquals(3, s.lives(), "the three starting lives are restored");
        assertEquals(70, s.orbsRemaining(),
                "the level-1 orb count (70) is restored");
        assertFalse(s.gameLost(), "the loss flag is cleared");
        assertFalse(s.gameWon(), "the win flag is clear");
        assertTrue(s.isPlaying(), "the fresh game is actively playable");

        // Player movement works again on the new game.
        int[] go = openDir(maze, s.charRow(), s.charCol());
        int beforeR = s.charRow();
        int beforeC = s.charCol();
        assertTrue(s.movePlayer(go[0], go[1], go[2]),
                "movement works after the restart");
        assertTrue(s.charRow() != beforeR || s.charCol() != beforeC,
                "the player actually moved to a new cell");
    }

    // Returns a direction {dr, dc, bit} whose TARGET cell is (tr, tc), i.e. a move
    // from (tr - dr, tc - dc) into (tr, tc) that is not blocked by a wall.
    private static int[] openDirInto(Maze maze, int tr, int tc) {
        for (int[] d : DIRS) {
            int nr = tr - d[0];
            int nc = tc - d[1];
            if (nr < 0 || nc < 0 || nr >= maze.getRows() || nc >= maze.getCols()) {
                continue;
            }
            if (!maze.hasWall(nr, nc, d[2])) {
                return d;
            }
        }
        throw new IllegalStateException("expected an open neighbour into " + tr + "," + tc);
    }
}
