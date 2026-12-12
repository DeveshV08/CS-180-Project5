# Animatronic Maze

## Run the game on Ed

Open the terminal in the top-level project folder containing `Main.java` and the image files. Run:

```bash
java Main.java
```

Click **Start Game** on the title screen to play.

## Compile and run the JUnit tests

From the same folder, compile all Java files using the provided JUnit jar:

```bash
javac -cp junit-platform-console-standalone-1.14.3.jar *.java
```

Then run the tests:

```bash
java -jar junit-platform-console-standalone-1.14.3.jar execute -cp . --scan-class-path
```
