**DEVESH VARADA**

**Extra Feature / Twist (Foxy's Stun)**
New enemy, called Foxy, appears in level 3. When Foxy catches the player, the player is stunned for 3 seconds and Foxy freezes for 10, giving the player 7 seconds to escape once movement returns, Foxy catching the player does not take a life. Three JUnit tests check that the player keeps their life, player movement unlocks at exactly 3 seconds, and Foxy can chase again at exactly 10 seconds.

**Decomposition**

| # | Step | Oracle |
|---|---|---|
| 1 | Render the maze + player | Eyes |
| 2 | WASD / Arrow Key movement | Eyes + test |
| 3 | Collision (walls block)  | Run + test |
| 4 | Add Freddy’s chase and catch detection | Eyes + run + test |
| 5 | Collect yellow orbs | Eyes + run + test |
| 6 | Freeze enemies for 7 seconds on freeze power-up pickup | Eyes + run |
| 7 | Add victory condition + restart | Run + test |
| 8 | Add Bonnie in level 2, can move through walls| Eyes + test |
| 9 | Title screen + status line | Eyes |
| 10 | levels 2 and 3 | Run + test |
| 11 | Animate movement and catches | Eyes |
| 12 | Add skip key ('K') | Run + test |
| 13 | Track three lives and end the game at zero | Run + test |
| 14 | Twist, add Foxy’s chase and trigger a jumpscare on contact | Run + test |
| 15 | Twist, apply and release the player’s and Foxy’s stuns | Eyes + run + test |


**The Tour**

| Requirement | Where to see it |
|---|---|
| Title and controls | Run `java Main.java`, click **Start Game**, and move with WASD or the arrow keys |
| Status | Hearts at the top left show lives. The top right shows the level and remaining orbs |
| World objects | Walls block the player, yellow orbs must be collected to clear each level, and freeze pickups stop all enemies for 7 seconds |
| Enemies and stages | Freddy chases from level 1. Bonnie joins in level 2 and can cross walls. Foxy joins in level 3. Levels 1 and 2 each have 70 orbs and 3 freeze powerups. Level 3 has 100 orbs and 1 powerup |
| Skip | Press 'K' on your keyboard to skip a level, skipping the last level automatically wins the game |
| Animation | Watch the player’s walk cycle, the sprites turning as they change direction and each enemy’s jumpscare on contact. |
| Twist | Level 3, when Foxy catches you, you are stunned for 3 seconds. Your hearts stay the same, and you regain movement 7 seconds before Foxy does. |
| Win and lose | Collect all orbs across all three levels to win, or press `K` on level 3 to see the win screen. To lose, get caught three times in total by Freddy or Bonnie. |
| Restart | After either ending, click **Play Again** for a fresh game or **Return to Title** for the start screen. |

**Entry 1 - Render the maze + player** (Step 1)

Prompt: Using the starter code provided, make a java swing maze game, create a character, make sure both render, nothing else for now

Result: REJECTED the first diff; it created three new files: `MazeSprite.java`, `Maze.java`, `CharacterSprite.java`. It also rewrote a small chunk of `Main.java`. Although the player character rendered successfully, the maze was a mess, it was split in two with no pathway connecting one part of the maze with another, the maze also had numerous dead-ends with no way for the character to escape a monster. Re-prompted: Using the starter code provided, make a java swing maze game, create a character as well, make sure both render, nothing else for now. Make sure there are numerous paths so the character doesnt run into a dead end, and no part of the maze is unconnected with another. ACCEPTED the second diff. it created two new files: `Maze.java` and `Character.java`, it rewrote `GamePanel.java` and `Main.java`. The agent successfully rendered a correct grid maze and player character. It added `carvePassages()` and `braid()` to `Maze.java` to ensure that every cell is reachable by the player and every hallway has no dead ends.

Verified By: ran `Main.java`, the maze was split into two and there were multiple dead-ends. Agent reported success. After the second diff, I re-ran `Main.java` and I could see that both the player character and maze grid rendered correctly, there were no visible disconnections between two corridors.

Went wrong: Spec gap, my first prompt asked for a maze and a character that both rendered, it didnt specify that every corridor had to be reachable or that I wanted alternative escape routes. After the re-prompt, it re-rendered the maze correctly, so I accepted the second diff.


**Entry 2 - WASD / Arrow Key movement & Wall Collision** (Step 2-3)

Prompt: Add a KeyListener so the arrow keys and WASD move the player sprite one cell per press.

Result: ACCEPTED the first diff; It modified the file `GamePanel.java` to implement KeyListener. It also correctly implemented `requestFocusInWindow()` so the KeyListener reliably receives events (KeyListener only fires when the component holds keyboard focus). It added `movePlayer()` which checks `maze.hasWall()` for the edge in the requested direction; if blocked it does nothing, otherwise it updates `charRow`/`charCol` by one cell and calls `repaint()`. The character's pixel position is recomputed from `charRow`/`charCol` each paint.

Verified By: ran `Main.java`, pressed the arrow keys and WASD and watched the window, the player sprite correctly responded to the respective key presses. The player correctly moved into open cells and was blocked by walls.

Went Wrong: Nothing.


**Entry 3 - Add Freddy’s chase and catch detection** (Step 4)

Prompt: Use Freddy.png as the sprite for the first enemy, draw it centered in the enemy’s maze cell. Scale it to fit one cell while keeping its proportions. it always spawns at the furthest cell from the player and it moves one cell at a time, when it comes in contact with the player sprite, the game ends, for the time being just reset the player and enemy positions to signify game over. The enemy moves on its own, and it moves on every 0.5 second interval.

Result: ACCEPTED the first diff; Created a new file `Enemy.java` which holds the sprite for the first enemy. Modified `Maze.java` to add enemy pathfinding (BFS pathfinding) so the enemy always takes the shortest route to the player. Changed `GamePanel.java` to add the enemy and to spawn it at the furthest cell from the player, also added automatic loss detection which checks if the player sprite comes in contact with the enemy sprite. 

Verified By: ran `Main.java` and watched the window, the enemy sprite spawned on the furthest cell from the player and moved one cell at a time on every 0.5 second interval irrespective of the player sprite's movement. When the player sprite came in contact with the enemy sprite, the game ended (which reset the player and enemy positions for the time being).

Went Wrong: Nothing.


**Entry 4 - Add victory condition + restart** (Step 7)

Prompt: The player wins when all of the orbs have been collected, after this happens the game stops and the text "Congrats! You have beaten the game" pops up on screen with the maze as the background, all of the enemies and the player freezes. Add a restart button on the top left which when clicked on restarts the game completely, everything goes back to default

Result: ACCEPTED the first diff; Modified `GamePanel.java` to continously check whether there are any remaining orbs, when the number of orbs is 0 it freezes both the enemy and the player and shows a win overlay. It also added a restart button which resets all entities to default for the entire game (i.e reset the game). The agent added `drawWinOverlay(Graphics2D)` which draws a bold 36pt white text, which says "Congrats! You have beaten the game", centered on the panel over a semi-transparent box, and is called at the end of `paintComponent` only when `gameWon` is true.

Verified By: ran `Main.java` and watched the window. After I collected all of the yellow orbs, the game froze (both the player and enemy froze) and a win overlay appeared with the text "Congrats! You have beaten the game". The restart button is in the top left which when clicked at any time restarted the game, the player and enemy went back to their original cell and all the yellow orbs and power-ups were randomly placed in the maze.

Went Wrong: Nothing.


**Entry 5 - Add Bonnie in level 2, can move through walls** (Step 8)

Prompt: Collecting all orbs advances the player from level 1 to level 2, then wins the game after level 2 (for now). Keep the same maze layout and randomize orb and power-up placement. In level 2, add Bonnie using Bonnie.png, centered and scaled proportionally to one cell. Bonnie chases the player one cell per second and can move through walls while staying inside the maze. Contact with either enemy resets the game to level 1.

Result: ACCEPTED the first diff; It modified `GamePanel.java` to add a second level and make it the final level (for now). It reused the existing `Enemy.java` sprite class to implement the second enemy (Bonnie), contact with any of the enemies sprite's sends the player all the way back to level 1 (for now). The agent implemented `stepBonnie()` which runs on its own timer, allowing Bonnie to move every 1 second. It moves through walls but `bonnieStep()` clamps it to the grid so it cannot leave the maze.

Verified By: ran `Main.java` and watched the window, I collected all of the orbs in level 1 and progressed to level 2, upon reaching the second level, Bonnie spawns in the top right of the maze and starts chasing the player. When I stood on the opposite side of a wall from Bonnie, it phased through the wall in an attempt to catch me. Freddy and Bonnie each sent me back to the start of level 1 when they caught me.

Went Wrong: Nothing


**Entry 6 - Animate movement and catches** (Step 11)

Prompt: Now add animation to the player and both enemies, the sprites of the player and both enemies turn to face the direction of travel. When Freddy catches the player, play `FreddyJumpscare.gif` in place of the current sprite and shrink the animation to fit the size of the cell. For Bonnie, play `BonnieJumpscare.gif` in place of the current sprite and shrink the animation to fit the size of the cell. Add a walk cycle animation for the player that plays when the player moves.

Result: ACCEPTED the first diff; It modified `GamePanel.java` so each sprite tracks a facing direction/angle, each sprite changes the direction it currently faces accordingly. When the player comes in contact with an enemy sprite, the enemy's respective "jumpscare" animation plays, shrunk to fit the size of the cell (either FreddyJumpscare.gif or BonnieJumpscare.gif). For the player's walk cycle animation, `startWalk()` in `Character.java` timestamps the current step and computes a frame-rate-independent leg swing so the legs and arms alternate and then settle back together when the player stops.

Verified By: ran `Main.java` and watched the window, the player and both animatronics turn to face their direction of travel. When the player sprite comes in contact with an enemy's sprite, the respective jumpscare animation plays. When the player moved, I saw a walk cycle animation play for a couple of frames that stops when the player stops moving.

Went Wrong: Nothing.


**Entry 7 - Apply and release the player’s and Foxy’s stuns (Twist)** (Step 15)

Prompt: When Foxy catches the player, it applies a 3 second stun after contact with the player, Foxy itself will be unable to move for 10 seconds before being allowed to chase the player again. Use Foxy.png as the sprite and FoxyJumpscare.gif as the jumpscare animation, shrink them both to fit the size of the cell. When foxy catches the player, the player does not lose a life, the player is simply stunned for 3 seconds.

Result: ACCEPTED the first diff; it modified `GamePanel.java`, Foxy is only activated when the player reaches level 3, implemented a move timer so Foxy moves one cell every 0.25 seconds. Agent animated Foxy so it always faces the direction of travel and plays its jumpscare animation when it catches the player. When caught, the player is stunned for 3 seconds, and Foxy is stunned for 10 seconds. While stunned, movePlayer early-returns via `isPlayerStunned()` (player cannot move); while cooling down, `isFoxyCoolingDown()` prevents Foxy from moving or catching. 

Verified By: ran `Main.java` and watched the window, Foxy became active only after I had reached level 3. When Foxy caught me, his jumpscare animation played and I was stunned for 3 seconds before being allowed to move (a 3 second timer was displayed in the top right of the window), my movement keys had no effect until the countdown ended. Foxy himself was stunned for about 10 seconds before he was able to start chasing me again. When Foxy caught me I didn't lose a life.

Went Wrong: Nothing.


**ART CREDITS**

- Freddy.png (https://www.deviantart.com/razvanandrei123/art/[Blender-FNAF]-Freddy-head-merch-render-893952660)
- Bonnie.png (https://www.deviantart.com/brusspictures/art/FNaF-C4D-%7C-FNaF-1-Bonnie-Head-850856396)
- Foxy.png (https://www.deviantart.com/yinyanggio1987/art/Foxy-the-Pirate-Head-Png-657470727)
- FreddyJumpscare.gif (https://www.deviantart.com/jwgkey/art/Freddy-ucn-jumpscare-936745125)
- BonnieJumpscare.gif (https://www.deviantart.com/rustyreddo/art/UCN-Styled-Bonnie-Jumpscare-863939491)
- FoxyJumpscare.gif (https://tenor.com/view/fnaf-foxy-jumpscare-gif-4292255790553336821)

- Player (Created and animated using Graphics2D with Zoo Code + qwen3)
- Freeze Powerups & Orbs (Drawn in Java using Graphics2D with Zoo Code + qwen3)
