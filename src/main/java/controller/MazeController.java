package controller;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Random;
import model.Maze;
import model.MazeCell;
import model.Player;

public class MazeController {
    private final Random random;
    private Maze maze;
    private Player player;
    private boolean playerExitedMaze;

    public MazeController() {
        this(new Random());
    }

    public MazeController(Random random) {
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
        int startPanelRow = maze.getStartPanelRow();
        int startPanelCol = maze.getStartPanelCol();

        if (player == null) {
            player = new Player(startPanelRow, startPanelCol);
        } else {
            player.setPosition(startPanelRow, startPanelCol);
        }
        playerExitedMaze = false;
    }

    public boolean canMovePlayer(MazeCell.Direction direction) {
        ensureReadyForMovement();
        int nextRow = player.getRow() + rowDelta(direction);
        int nextCol = player.getCol() + colDelta(direction);
        if (!maze.isInPanelBounds(nextRow, nextCol)) {
            return false;
        }
        return maze.isOpenPanel(nextRow, nextCol);
    }

    public boolean movePlayer(MazeCell.Direction direction) {
        ensureReadyForMovement();
        if (playerExitedMaze || !canMovePlayer(direction)) {
            return false;
        }

        int nextRow = player.getRow() + rowDelta(direction);
        int nextCol = player.getCol() + colDelta(direction);
        player.setPosition(nextRow, nextCol);
        return true;
    }

    public boolean isPlayerAtEnd() {
        ensureReadyForMovement();
        return player.getRow() == maze.getEndPanelRow()
                && player.getCol() == maze.getEndPanelCol();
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
            int tileRow = player.getRow();
            int tileCol = player.getCol();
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
