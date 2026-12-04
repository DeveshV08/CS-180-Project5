import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

/**
 * Maze class
 * Generates a fully-connected maze using a randomized depth-first search
 * (recursive backtracker), then "braids" it by removing dead-end walls so the
 * layout has numerous looping paths and effectively no dead ends.
 *
 * Connectivity guarantee: the backtracker carves a spanning tree over every
 * cell, so all cells are reachable from all others. Braiding only ever REMOVES
 * walls (never adds them), so the maze stays fully connected while gaining
 * extra loops/routes.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */
class Maze {

    // Wall bitmask stored per cell (N=1, E=2, S=4, W=8)
    private static final int N = 1;
    private static final int E = 2;
    private static final int S = 4;
    private static final int W = 8;

    private final int rows;
    private final int cols;
    // walls[r][c] holds the bit mask of walls that are still present for that cell
    private final int[][] walls;
    private final Random rng;

    public Maze(int rows, int cols, long seed) {
        this.rows = Math.max(2, rows);
        this.cols = Math.max(2, cols);
        this.rng = new Random(seed);
        this.walls = new int[this.rows][this.cols];

        // Start with a solid block: every wall present
        for (int r = 0; r < this.rows; r++) {
            for (int c = 0; c < this.cols; c++) {
                walls[r][c] = N | E | S | W;
            }
        }

        carvePassages();
        braid(1.0); // remove all dead ends -> guaranteed no dead ends, many loops
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public boolean hasWall(int r, int c, int wallBit) {
        return (walls[r][c] & wallBit) != 0;
    }

    // Wall bit constants exposed for rendering
    public static int wallN() { return N; }
    public static int wallE() { return E; }
    public static int wallS() { return S; }
    public static int wallW() { return W; }

    // Carve a perfect maze (spanning tree) via randomized depth-first search
    private void carvePassages() {
        boolean[][] visited = new boolean[rows][cols];
        Deque<int[]> stack = new ArrayDeque<>();
        visited[0][0] = true;
        stack.push(new int[] {0, 0});

        while (!stack.isEmpty()) {
            int[] cur = stack.peek();
            int r = cur[0];
            int c = cur[1];

            List<int[]> neighbors = unvisitedNeighbors(r, c, visited);
            if (neighbors.isEmpty()) {
                stack.pop();
                continue;
            }

            int[] n = neighbors.get(rng.nextInt(neighbors.size()));
            int nr = n[0];
            int nc = n[1];
            removeWallBetween(r, c, nr, nc);
            visited[nr][nc] = true;
            stack.push(new int[] {nr, nc});
        }
    }

    private List<int[]> unvisitedNeighbors(int r, int c, boolean[][] visited) {
        List<int[]> out = new ArrayList<>();
        if (r - 1 >= 0 && !visited[r - 1][c]) out.add(new int[] {r - 1, c});
        if (c + 1 < cols && !visited[r][c + 1]) out.add(new int[] {r, c + 1});
        if (r + 1 < rows && !visited[r + 1][c]) out.add(new int[] {r + 1, c});
        if (c - 1 >= 0 && !visited[r][c - 1]) out.add(new int[] {r, c - 1});
        return out;
    }

    // Remove the shared wall between two orthogonally adjacent cells
    private void removeWallBetween(int r1, int c1, int r2, int c2) {
        if (r2 == r1 - 1) {          // neighbor is North
            walls[r1][c1] &= ~N;
            walls[r2][c2] &= ~S;
        } else if (c2 == c1 + 1) {   // neighbor is East
            walls[r1][c1] &= ~E;
            walls[r2][c2] &= ~W;
        } else if (r2 == r1 + 1) {   // neighbor is South
            walls[r1][c1] &= ~S;
            walls[r2][c2] &= ~N;
        } else if (c2 == c1 - 1) {   // neighbor is West
            walls[r1][c1] &= ~W;
            walls[r2][c2] &= ~E;
        }
    }

    // Braiding: open a wall at each dead-end cell to create loops and extra routes.
    // braidChance in [0,1]; using 1.0 removes every dead end. We loop until no
    // dead ends remain (a single pass can leave some because opening one wall can
    // turn a neighbor into a new dead end), so the result has many paths and no
    // dead ends while staying fully connected (we only ever remove walls).
    private void braid(double braidChance) {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    if (openDirectionCount(r, c) == 1 && rng.nextDouble() < braidChance) {
                        // Only consider directions that still have a wall to remove
                        List<int[]> candidates = new ArrayList<>();
                        if (r - 1 >= 0 && hasWall(r, c, N)) candidates.add(new int[] {r - 1, c});
                        if (c + 1 < cols && hasWall(r, c, E)) candidates.add(new int[] {r, c + 1});
                        if (r + 1 < rows && hasWall(r, c, S)) candidates.add(new int[] {r + 1, c});
                        if (c - 1 >= 0 && hasWall(r, c, W)) candidates.add(new int[] {r, c - 1});
                        if (!candidates.isEmpty()) {
                            int[] n = candidates.get(rng.nextInt(candidates.size()));
                            removeWallBetween(r, c, n[0], n[1]);
                            changed = true;
                        }
                    }
                }
            }
        }
    }

    private int openDirectionCount(int r, int c) {
        int remaining = walls[r][c];
        int open = 0;
        if ((remaining & N) == 0) open++;
        if ((remaining & E) == 0) open++;
        if ((remaining & S) == 0) open++;
        if ((remaining & W) == 0) open++;
        return open;
    }
}
