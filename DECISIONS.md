
**DEVESH VARADA**

**Extra Feature / Twist (Foxy's Jumpscare)**
My twist is a third enemy, called Foxy, which appears in the third and final level. It is faster than the player and when it comes in contact with the player, it stuns the player for 3 seconds, after stunning the player, Foxy is locked in place for 10 seconds before being allowed to move again, so the player has 7 seconds after regaining control before Foxy begins to chase the player again. 
My tests check:
- Contact with Foxy immediately blocks the player’s movement.
- A move is still blocked just before 3 seconds and succeeds at 3 seconds.
- Foxy stays in place before 10 seconds has passed and can chase again at 10 seconds.


**Decomposition**

| # | Step | Oracle |
| ----- | ----- | ----- |
| 1 | Both Grid and player renders on screen | Eyes |
| 2 | WASD / Arrow Key movement | Eyes + Test |
| 3 | Collision (walls block) | Run + Test |
| 4 | Enemy movement  + first enemy chases (Freddy Fazebear) + lose condition | Eyes + Run + Test |
| 5 | Yellow Orbs to be collected by Player | Eyes + Run + Test |
| 6 | Implement a speed-boost power up that spawns randomly in the maze which gives a temporary speed boost to the player | eyes + run |
| 7 | Victory condition (collect all orbs in each of the 3 levels) + restart | Run + Test |
| 8 | Second enemy chases (Bonnie) appears in level 2, can go through walls | Test + eyes |
| 9 | Title screen + status line | Eyes |
| 10 | Levels 2 and 3 | test + run |
| 11 | Animation for player and atleast one enemy + hit and pickup effects | eyes |
| 12 | Add a 'skip' button which skips an entire level when pressed | run + test |
| 13 | Twist, third enemy chases (Foxy) appears in level 3, 'jumpscares' player when comes in contact with player,	detect when the jumpscare triggers. | Test + run |
| 14 | Twist, when 'jumpscared', apply a three second stun on player, and restore movement when it ends. | Test + eyes + run |
