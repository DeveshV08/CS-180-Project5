
**DEVESH VARADA**

**Extra Feature / Twist (Foxy's Stun)**
My twist is a third enemy, called Foxy, which appears in the third and final level. It is faster than both Freddy and Bonnie and when it comes in contact with the player, it stuns the player for 3 seconds, after stunning the player, Foxy is locked in place for 10 seconds before being allowed to move again, so the player has 7 seconds after regaining control before Foxy begins to chase the player again. It is the only enemy that does not take a life when it catches the player.
My tests check:
- Player does not lose a life when caught by Foxy
- After being caught by Foxy, a player move is still blocked just before 3 seconds and succeeds at 3 seconds.
- Foxy stays in place before 10 seconds has passed and can chase again at 10 seconds.


**Decomposition**

| # | Step | Oracle |
| ----- | ----- | ----- |
| 1 | Both Grid and player renders on screen | Eyes |
| 2 | WASD / Arrow Key movement | Eyes + Test |
| 3 | Collision (walls block) | Run + Test |
| 4 | Enemy movement  + first enemy chases (Freddy Fazebear) + lose condition | Eyes + Run + Test |
| 5 | Yellow Orbs to be collected by Player | Eyes + Run + Test |
| 6 | Implement a freeze powerup which stuns all enemies in place for 7 seconds (Freeze powerup replaced the originally planned speedboost powerup) | eyes + run |
| 7 | Victory condition (collect all orbs) + restart | Run + Test |
| 8 | Second enemy chases (Bonnie) appears in level 2, can go through walls | Test + eyes |
| 9 | Title screen + status line | Eyes |
| 10 | Levels 2 and 3 | test + run |
| 11 | Animation for player and atleast one enemy + hit effect | eyes |
| 12 | Add a 'skip' key which skips an entire level when pressed ('K') | run + test |
| 13 | Implement a 3 lives system, when caught by either Freddy or Bonnie the player loses a life, only when the player loses all 3 lives does the game end | Test + run |
| 14 | Twist, third enemy chases (Foxy) appears in level 3, 'jumpscares' player when comes in contact with player,	detect when the jumpscare triggers | Test + run |
| 15 | Twist, when 'jumpscared', apply a three second stun on player, and restore movement when it ends. Also apply a 10 second stun on Foxy before he is allowed to chase the player again | Test + eyes + run |


**The Tour**

| Requirement | Where to see it |
| ----------- | --------------- |
| Title Screen | Run the game | 
| How to Win | Collect all of the yellow orbs in all of the three levels to win (alternatively, press 'K' to skip each level) |
| How to lose | Get caught three times by an enemy (you have three lives), only getting caught by Freddy and Bonnie takes a life, Foxy simply stuns the player for 3 seconds |
| Restarting | Click the button to go to the title screen after a win or loss, then click on the start button on the title screen. Alternatively, click on the "Play Again" button after either losing all 3 lives or beating all 3 levels |
| Status on the screen during play | The three lives counter represented with three hearts in the top left, the level counter in the top right, and the remaining orbs counter on the top right |
| Skip key | Press 'K' on your keyboard to skip each level, pressing 'K' on the last level automatically wins the game and shows the victory screen |
| A player character with player controls | Move with arrow keys or WASD |
| At least two kinds of opponents or hazards that move on their own and behave differently | Freddy appears from level 1 onwards and chases the player, Bonnie appears from level 2 onwards and chases the player but can go through walls, finally, (TWIST) Foxy appears only in level 3 and chases the player, it applies a 3 second stun on the player when the player is caught |
| At least three kinds of things in the world that affect play | Walls block the player and enemies (except Bonnie); Yellow orbs to be collected by the player; Freeze power-ups randomly placed within the maze which when walked on by the player applies a 7 second stun on all enemies |
| At least three stages | There are three levels, levels 1 and 2 contain 70 orbs while level 3 contains 100. Freddy spawns from level 1 onwards, Bonnie from level 2, and Foxy only in level 3. 3 freeze power-ups in level 1 and 2 but only 1 in level 3. To progress through each level, the player has to collect all of the orbs |
| The player character and at least one kind of opponent are animated | The player and the enemies turn to face the direction of travel. When the player is caught by an enemy, the enemy's respective jumpscare animation plays. The player has a walk cycle that plays when it moves|
| Twist | A third enemy, named Foxy, appears in level 3 and chases the player, it stuns the player for 3 seconds when the player is caught. After stunning the player, Foxy is locked in place for 10 seconds before being allowed to move again. It only appears in the third and final level |



**Entry 1 - Grid + Player Rendering** (Step 1)

Prompt: Using the starter code provided, make a java swing maze game, create a character, make sure both render, nothing else for now

Result: REJECTED the first diff; it created three new files: `MazeSprite.java`, `Maze.java`, `CharacterSprite.java`. It also rewrote a small chunk of `Main.java`. Although the player character rendered successfully, the maze was a mess, it was split in two with no pathway connecting one part of the maze with another, the maze also had numerous dead-ends with no way for the character to escape a monster. Re-prompted: Using the starter code provided, make a java swing maze game, create a character as well, make sure both render, nothing else for now. Make sure there are numerous paths so the character doesnt run into a dead end, and no part of the maze is unconnected with another. ACCEPTED the second diff. it created two new files: `Maze.java` and `Character.java`, it rewrote `GamePanel.java` and `Main.java`. The agent successfully rendered a correct grid maze and player character. It added `carvePassages()` and `braid()` to `Maze.java` to ensure that every cell is reachable by the player and every hallway has no dead ends.

Verified By: ran `Main.java`, the maze was split into two and there were multiple dead-ends. Agent reported success. After the second diff, I re-ran `Main.java` and I could see that both the player character and maze grid rendered correctly, there were no visible disconnections between two corridors.

Went wrong: Spec gap, my first prompt asked for a maze and a character that both rendered, it didnt specify that every corridor had to be reachable or that I wanted alternative escape routes. The agent incorrectly rendered the maze, I found two disconnected areas, Told it to make sure there are no dead-ends and no part of the maze is disconnected with another, it re-rendered the maze correctly, so I accepted the second diff.


**Entry 2 - WASD / Arrow Key movement & Wall Collision** (Step 2-3)

Prompt: Add a KeyListener so the arrow keys and WASD move the player sprite one cell per press.

Result: ACCEPTED the first diff; It modified the file `GamePanel.java` to implement KeyListener. It also correctly implemented `requestFocusInWindow()` so the KeyListener reliably receives events (KeyListener only fires when the component holds keyboard focus). It added `movePlayer()` which checks `maze.hasWall()` for the edge in the requested direction; if blocked it does nothing, otherwise it updates `charRow`/`charCol` by one cell and calls `repaint()`. The character's pixel position is recomputed from `charRow`/`charCol` each paint.

Verified By: ran `Main.java`, pressed the arrow keys and WASD and watched the window, the player sprite correctly responded to the respective key presses. The player correctly moved into open cells and was blocked by walls.

Went Wrong: Nothing.



**Entry 3 - Enemy Movement + first enemy chases (Freddy Fazebear) + lose condition** (Step 4)

Prompt: Use Freddy.png as the sprite for the first enemy, draw it centered in the enemy’s maze cell. Scale it to fit one cell while keeping its proportions. it always spawns at the furthest cell from the player and it moves one cell at a time, when it comes in contact with the player sprite, the game ends, for the time being just reset the player and enemy positions to signify game over. The enemy moves on its own, and it moves on every 0.5 second interval.

Result: ACCEPTED the first diff; Created a new file `Enemy.java` which holds the sprite for the first enemy. Modified `Maze.java` to add enemy pathfinding (BFS pathfinding) so the enemy always takes the shortest route to the player. Changed `GamePanel.java` to add the enemy and to spawn it at the furthest cell from the player, also added automatic loss detection which checks if the player sprite comes in contact with the enemy sprite. 

Verified By: ran `Main.java` and watched the window, the enemy sprite spawned on the furthest cell from the player and moved one cell at a time on every 0.5 second interval irrespective of the player sprite's movement. When the player sprite came in contact with the enemy sprite, the game ended (which reset the player and enemy positions for the time being).

Went Wrong: Nothing.



**Entry 4 - Victory condition (collect all orbs) + restart** (Step 7)

Prompt: The player wins when all of the orbs have been collected, after this happens the game stops and the text "Congrats! You have beaten the game" pops up on screen with the maze as the background, all of the enemies and the player freezes. Add a restart button on the top left which when clicked on restarts the game completely, everything goes back to default

Result: ACCEPTED the first diff; Modified `GamePanel.java` to continously check whether there are any remaining orbs, when the number of orbs is 0 it freezes both the enemy and the player and shows a win overlay. It also added a restart button which resets all entities to default for the entire game (i.e reset the game). The agent added `drawWinOverlay(Graphics2D)` which draws a bold 36pt white text, which says "Congrats! You have beaten the game", centered on the panel over a semi-transparent box, and is called at the end of `paintComponent` only when `gameWon` is true.

Verified By: ran `Main.java` and watched the window. After I collected all of the yellow orbs, the game froze (both the player and enemy froze) and a win overlay appeared with the text "Congrats! You have beaten the game". The restart button is in the top left which when clicked at any time restarted the game, the player and enemy went back to their original cell and all the yellow orbs and power-ups were randomly placed in the maze.

Went Wrong: Nothing.



**Entry 5 - Second enemy chases (Bonnie) appears in level 2, can go through walls** (Step 8)

Prompt: After the player collects all of the orbs in level 1, they progress through to level 2, only after they collect all of the orbs in level 2 they win the game, level 2 keeps the same layout as level 1 but the orbs and powerup placements stay randomized, From level 2 onwards there is a second enemy which uses Bonnie.png as its sprite, draw it centered in the enemy’s maze cell. Scale it to fit one cell while keeping its proportions. Bonnie is the only enemy that can go through walls , but it cannot leave the maze confinements. it moves one cell at a time on every 1 second intervals, when any of the enemy's sprite comes in contact with the player's sprite, the game resets to level 1.

Result: ACCEPTED the first diff; It modified `GamePanel.java` to add a second level and make it the final level (for now), it also added the level number to the top right of the screen. It reused the existing `Enemy.java` sprite class to implement the second enemy (Bonnie), It made it so that any contact with any of the enemies sprite's sends the player all the way back to level 1. The agent implemented `stepBonnie()` which runs on its own timer, allowing Bonnie to move every 1 second. It moves through walls but `bonnieStep()` clamps it to the grid so it cannot leave the maze.

Verified By: ran `Main.java` and watched the window, I collected all of the orbs in level 1 and progressed to level 2, upon reaching the second level, Bonnie spawns in the top right of the maze and starts chasing the player. When I stood on the opposite side of a wall from Bonnie, it phased through the wall in an attempt to catch me. Freddy and Bonnie each sent me back to the start of level 1 when they caught me.

Went Wrong: Nothing



**Entry 6 - Animation for player and at least one enemy + hit effect** (Step 11)

Prompt: Now add animation to the player and both enemies, the sprites of the player and both enemies turn to face the direction of travel. When Freddy catches the player, play `FreddyJumpscare.gif` in place of the current sprite and shrink the animation to fit the size of the cell. For Bonnie, play `BonnieJumpscare.gif` in place of the current sprite and shrink the animation to fit the size of the cell. Add a walk cycle animation for the player that plays when the player moves.

Result: ACCEPTED the first diff; It modified `GamePanel.java` so each sprite tracks a facing direction/angle, each sprite changes the direction it currently faces accordingly. When the player comes in contact with an enemy sprite, the enemy's respective "jumpscare" animation plays, shrunk to fit the size of the cell (either FreddyJumpscare.gif or BonnieJumpscare.gif). For the player's walk cycle animation, `startWalk()` in `Character.java` timestamps the current step and computes a frame-rate-independent leg swing so the legs and arms alternate and then settle back together when the player stops.

Verified By: ran `Main.java` and watched the window, the player and both animatronics turn to face their direction of travel. When the player sprite comes in contact with an enemy's sprite, the respective jumpscare animation plays only for that enemy (Freddy’s GIF played when he caught me, and Bonnie’s GIF played when he caught me), followed by the loss of a life. When the player moved, I saw a walk cycle animation play for a couple of frames that stops when the player stops moving.

Went Wrong: Nothing.



**Entry 7 - Foxy appears in Level 3, stuns player for 3 seconds & Foxy for 10 seconds when the player is caught by Foxy (Twist)** (Step 14-15)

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
