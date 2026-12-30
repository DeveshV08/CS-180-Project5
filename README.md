# Maze Chase Game (Animatronic Maze)

A 2D maze chase game developed in Java using Swing, inspired by Five Nights at Freddy's. Players navigate a maze, collect orbs, avoid enemies and progress through three increasingly challenging levels.

## Features

- Three levels with increasing difficulty.
- WASD and arrow key movement.
- Wall collision detection.
- Enemy AI using Breadth-First Search (BFS).
- Collectible orbs and power-ups.
- Animated character sprites and jumpscare effects.
- Restart functionality.
- 10 JUnit tests to verify game mechanics.

## Enemies

| Enemy | Behaviour | Introduced |
|---|---|---|
| Freddy | Chases the player using BFS pathfinding. | Level 1 |
| Bonnie | Chases the player and can pass through walls. | Level 2 |
| Foxy | Stuns the player for 3 seconds and becomes immobilized for 10 seconds upon contact. | Level 3 |

## Controls

| Key | Action |
|---|---|
| W / Up Arrow | Move up |
| A / Left Arrow | Move left |
| S / Down Arrow | Move down |
| D / Right Arrow | Move right |

Collect all the orbs while avoiding enemies to progress through the levels and win the game.

## Technologies Used

- Java
- Java Swing
- JUnit
- Breadth-First Search (BFS)
- Object-Oriented Programming

## How to Run

1. Clone this repository.
2. Open the project in IntelliJ IDEA or another Java-compatible IDE.
3. Run `Main.java`.

## Testing

The project includes 10 JUnit tests covering core game mechanics, including collision detection, player movement and timed enemy interactions.

## Development Process

This project was developed as part of Purdue University's CS 18000 course using an iterative, AI-assisted development approach. Features were broken down into smaller tasks, implemented, reviewed and verified through manual testing and automated JUnit tests.

## Acknowledgements

The game is inspired by Five Nights at Freddy's. The original characters belong to their respective copyright holders.

## Author

Devesh Varada

Computer Science — Purdue University
