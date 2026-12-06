import java.awt.*;
import javax.swing.*;

/**
 * Main class
 * Entry point for the maze game.
 * Uses SwingUtilities.invokeLater to build the GUI on the Event Dispatch Thread,
 * generates a fully-connected maze, and wires it into a GamePanel that renders
 * the maze and the player character.
 *
 * @author Purdue CS
 * @version April 10, 2026
 */

public class Main {

    // Grid dimensions for the maze (rows x cols)
    private static final int MAZE_ROWS = 15;
    private static final int MAZE_COLS = 20;

    // Main method for the program
    public static void main(String[] args) {
        // Run the GUI
        createGUI();
    }

    /*
     * Declares the invokeLater()
     * Sets up the JFrame and GamePanel and generates the maze
     */
    private static void createGUI() {
        SwingUtilities.invokeLater(() -> {
            // Initialize JFrame
            JFrame frame = new JFrame("Maze Game");

            // Generate a fully-connected maze (seeded for a reproducible layout)
            Maze maze = new Maze(MAZE_ROWS, MAZE_COLS, 20260410L);

            // Initialize GamePanel to a dark green background and give it the maze
            GamePanel panel = new GamePanel(Color.decode("#2f7a30"), maze);

            // Set up the frame parameters and make visible
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(800, 600);
            frame.setLocationRelativeTo(null);
            frame.add(panel);
            frame.setVisible(true);
            // Ensure the panel has keyboard focus so KeyListener events register
            panel.requestFocusInWindow();
        });
    }
}
