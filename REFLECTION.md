
**(ENTRY 1) Maze Grid + Player Render**

First Prompt: Using the starter code provided, make a java swing maze game, create a character, make sure both render, nothing else for now

Second Prompt: Using the starter code provided, make a java swing maze game, create a character as well, make sure both render, nothing else for now. Make sure there are numerous paths so the character doesnt run into a dead end, and no part of the maze is unconnected with another

Result: REJECTED the first diff; the agent created three new files (`MazeSprite.java`, `Maze.java`, and `CharacterSprite.java`) and rewrote a small portion of `Main.java`. While the player character rendered properly on screen, the maze layout was broken, it was split into two completely separate sections with no connecting pathway between them and it contained numerous dead ends that would trap the player with no way to escape an enemy. Re-prompted, ACCEPTED the second diff; the agent created two new files (`Maze.java and Character.java`) and rewrote `GamePanel.java` and `Main.java`, successfully rendering a connected grid maze and player character with no dead-ends.

Verified By: Ran `Main.java` after the first diff and observed that the maze was split into two disconnected halves and contained multiple dead ends, even though the agent reported success. After the second diff, re-ran `Main.java` and confirmed visually that both the player character and the maze grid rendered properly. I had visually confirmed that the two previously separated sections now had a connecting route and I could see no more visible disconnects or dead ends. Zoo also ran `MazeCheck`, which reported `connected=true`, `reachable=300/300` and `deadEnds=0` for the generated maze, reporting that all cells in the maze were reachable.

Went wrong: Spec gap in the initial prompt, the prompt asked only for a maze and a character to render, without specifying that the maze required full hallway connectivity across the entire maze or alternative escape routes to avoid dead ends. Because of the vaugeness of the prompt, the agent generated a flawed maze with two seperated regions and multiple dead ends on the first diff. Explicitly requiring multiple paths, no dead ends and full connectivity in the second prompt resolved the issue, leading to a working layout that I accepted on the second diff.

Recovery technique: Re-prompted the agent with explicit structural information requiring multiple paths, no dead ends and full connectivity across the maze after rejecting the first diff that split the layout into two disconnected halves.

What I would do better next time: Write clearer requirements and more detailed specs upfront to close a spec gap. I would state exact rules and edge cases in the prompt such as full connectivity across the whole maze, multiple paths or loops and no dead ends. I would also close knowledge gaps by giving the agent clear context on the starter code, grid format and expected the behavior of the program so it does not try and guess what is missing.

**What the agent did to fix the problem (Key Excerpt):**

The Agent implemented two methods in `Maze.java` to fix the original code. 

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

The first method was `carvePassages()`, it runs an iterative randomized depth-first search using a stack to ensure that all cells are reachable by the player, i.e no one part of the maze is unreachable by the player.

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

The second method was `braid()`, it looks for cells with only one open exit. At a selected dead end, it opens a wall to a neighboring cell if one is available. This gives the player a second way out and creates a loop while keeping the maze connected. Because braiding only ever removes walls, the maze stays fully connected while gaining many extra loops/routes. 

    

