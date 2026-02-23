package core;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Random;

public class MazeManager {
    private final Random random;
    private Maze maze;
    private Player player;
    private boolean playerExitedMaze;

    public MazeManager() {
        this(new Random());
    }

    public MazeManager(Random random) {
        this.random = Objects.requireNonNull(random, "random cannot be null");
    }

    public Maze getMaze() {
        return maze;
    }

    public Player getPlayer() {
        return player;
    }

    public void generateNewMaze(int rows, int cols) {
        Maze newMaze = new Maze(rows, cols, random);
        newMaze.generate();
        setMaze(newMaze);
    }

    public void setMaze(Maze maze) {
        this.maze = Objects.requireNonNull(maze, "maze cannot be null");
        placePlayerAtStart();
    }

    public void placePlayerAtStart() {
        ensureMazeSet();
        MazeCell start = maze.getStartCell();
        if (start == null) {
            throw new IllegalStateException("Maze start cell is not set. Generate or load a valid maze first.");
        }

        if (player == null) {
            player = new Player(start.getRow(), start.getCol());
        } else {
            player.setPosition(start.getRow(), start.getCol());
        }
        playerExitedMaze = false;
    }

    public boolean canMovePlayer(MazeCell.Direction direction) {
        ensureReadyForMovement();
        return maze.canMove(player.getRow(), player.getCol(), direction);
    }

    public boolean movePlayer(MazeCell.Direction direction) {
        ensureReadyForMovement();
        if (playerExitedMaze || !canMovePlayer(direction)) {
            return false;
        }

        int nextRow = player.getRow() + rowDelta(direction);
        int nextCol = player.getCol() + colDelta(direction);
        if (!maze.isInBounds(nextRow, nextCol)) {
            playerExitedMaze = true;
            return true;
        }

        player.setPosition(nextRow, nextCol);
        return true;
    }

    public boolean isPlayerAtEnd() {
        ensureReadyForMovement();
        MazeCell end = maze.getEndCell();
        return !playerExitedMaze && end != null
                && player.getRow() == end.getRow()
                && player.getCol() == end.getCol();
    }

    public boolean hasPlayerExitedMaze() {
        return playerExitedMaze;
    }

    public BufferedImage generateImageWithPlayer() {
        return generateImageWithPlayer(
                16,
                new Color(60, 60, 60),
                Color.WHITE,
                new Color(46, 204, 113),
                new Color(231, 76, 60),
                new Color(52, 152, 219)
        );
    }

    public BufferedImage generateImageWithPlayer(
            int pixelPerTile,
            Color wallColor,
            Color pathColor,
            Color startColor,
            Color endColor,
            Color playerColor
    ) {
        ensureReadyForMovement();

        BufferedImage image = maze.generateImage(pixelPerTile, wallColor, pathColor, startColor, endColor);
        drawPlayerOnImage(image, pixelPerTile, playerColor);
        return image;
    }

    public BufferedImage generateImageWithPlayer(BufferedImage mazeImage, int pixelPerTile, Color playerColor) {
        ensureReadyForMovement();
        BufferedImage image = new BufferedImage(
                mazeImage.getWidth(),
                mazeImage.getHeight(),
                BufferedImage.TYPE_INT_RGB
        );
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.drawImage(mazeImage, 0, 0, null);
        } finally {
            graphics.dispose();
        }
        drawPlayerOnImage(image, pixelPerTile, playerColor);
        return image;
    }

    public void saveImageWithPlayer(Path outputPath) throws IOException {
        maze.saveImage(generateImageWithPlayer(), outputPath);
    }

    public void saveImageWithPlayer(
            Path outputPath,
            int pixelPerTile,
            Color wallColor,
            Color pathColor,
            Color startColor,
            Color endColor,
            Color playerColor
    ) throws IOException {
        maze.saveImage(
                generateImageWithPlayer(pixelPerTile, wallColor, pathColor, startColor, endColor, playerColor),
                outputPath
        );
    }

    private void drawPlayerOnImage(BufferedImage image, int pixelPerTile, Color playerColor) {
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setColor(playerColor);
            int tileRow = player.getRow() * 2 + 1;
            int tileCol = player.getCol() * 2 + 1;
            int x = tileCol * pixelPerTile;
            int y = tileRow * pixelPerTile;
            int margin = Math.max(1, pixelPerTile / 4);
            int diameter = Math.max(1, pixelPerTile - margin * 2);
            graphics.fillOval(x + margin, y + margin, diameter, diameter);
        } finally {
            graphics.dispose();
        }
    }

    private void ensureMazeSet() {
        if (maze == null) {
            throw new IllegalStateException("Maze is not set.");
        }
    }

    private void ensureReadyForMovement() {
        ensureMazeSet();
        if (player == null) {
            throw new IllegalStateException("Player is not initialized.");
        }
    }

    private int rowDelta(MazeCell.Direction direction) {
        return switch (direction) {
            case TOP -> -1;
            case RIGHT, LEFT -> 0;
            case BOTTOM -> 1;
        };
    }

    private int colDelta(MazeCell.Direction direction) {
        return switch (direction) {
            case TOP, BOTTOM -> 0;
            case RIGHT -> 1;
            case LEFT -> -1;
        };
    }
}
