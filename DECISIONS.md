
**DEVESH VARADA**


**Decomposition**

| # | Step | Oracle |
| ----- | ----- | ----- |
| 1 | Both Grid and player renders on screen | Eyes |
| 2 | WASD / Arrow Key movement | Eyes + Test |
| 3 | 






*Entry 1 - Grid + Player Rendering*
- Prompt: Using the starter code provided, make a java swing maze game, create a character, make sure both render, nothing else for now
- Result: REJECTED the first diff; it created three new files: "MazeSprite.java", "Maze.java", "CharacterSprite.java". It also rewrote a small chunk of "Main.java". Although the player character rendered successfully, the maze was a mess, it was split in two with no pathway connecting one part of the maze with another, the maze also had numerous dead-ends with no way for the character to escape a monster. Re-prompted: "Using the starter code provided, make a java swing maze game, create a character as well, make sure both render, nothing else for now. Make sure there are numerous paths so the character doesnt run into a dead end, and no part of the maze is unconnected with another". ACCEPTED the second diff. it created two new files: "Maze.java" and "Character.java", it rewrote "GamePanel.java" and 'Main.java". The agent successfully rendered a correct grid maze and player character.
- Verified By: ran "Main.java", the maze was split into two and there were multiple dead-ends. Agent reported success. After the second diff, i re-ran "Main.java" and i could see that both the player character and maze grid rendered correctly, there were no visible disconnections between two corridors.
- Went wrong: Spec gap, my first prompt asked for a maze and a character that both rendered, it didnt specify that every corridor had to be reachable or that i wanted alternative escape routes. The agent incorrectly rendered the maze, i found two disconnected areas, Told it to make sure there are no dead-ends and no part of the maze is disconnected with another, it re-rendered the maze correctly, so i accepted the second diff.
