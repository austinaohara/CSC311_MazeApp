package model;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;

public class Maze {
    private final int rows;
    private final int cols;
    private final MazeCell[][] grid;
    private final Random random;
    private MazeCell startCell;
    private MazeCell endCell;
    private PerimeterOpening startOpening;
    private PerimeterOpening endOpening;

    public Maze(int rows, int cols) {
        this(rows, cols, new Random());
    }

    public Maze(int rows, int cols, Random random) {
        if (rows <= 0 || cols <= 0) {
            throw new IllegalArgumentException("Maze dimensions must be positive.");
        }

        this.rows = rows;
        this.cols = cols;
        this.random = Objects.requireNonNull(random, "random cannot be null");
        this.grid = new MazeCell[rows][cols];
        initializeGrid();
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public MazeCell getCell(int row, int col) {
        if (!isInBounds(row, col)) {
            throw new IndexOutOfBoundsException("Cell out of bounds: (" + row + ", " + col + ")");
        }
        return grid[row][col];
    }

    public MazeCell getStartCell() {
        return startCell;
    }

    public MazeCell getEndCell() {
        return endCell;
    }

    public MazeCell.Direction getStartOuterDirection() {
        return startOpening == null ? null : startOpening.outerDirection;
    }

    public MazeCell.Direction getEndOuterDirection() {
        return endOpening == null ? null : endOpening.outerDirection;
    }

    public int getPanelRows() {
        return rows * 2 + 1;
    }

    public int getPanelCols() {
        return cols * 2 + 1;
    }

    public boolean isInPanelBounds(int panelRow, int panelCol) {
        return panelRow >= 0 && panelRow < getPanelRows() && panelCol >= 0 && panelCol < getPanelCols();
    }

    public boolean isOpenPanel(int panelRow, int panelCol) {
        if (!isInPanelBounds(panelRow, panelCol)) {
            return false;
        }
        return !buildWallGrid()[panelRow][panelCol];
    }

    public int getStartPanelRow() {
        if (startOpening == null) {
            throw new IllegalStateException("Start opening is not set.");
        }
        return startOpening.row * 2 + 1 + rowDelta(startOpening.outerDirection);
    }

    public int getStartPanelCol() {
        if (startOpening == null) {
            throw new IllegalStateException("Start opening is not set.");
        }
        return startOpening.col * 2 + 1 + colDelta(startOpening.outerDirection);
    }

    public int getEndPanelRow() {
        if (endOpening == null) {
            throw new IllegalStateException("End opening is not set.");
        }
        return endOpening.row * 2 + 1 + rowDelta(endOpening.outerDirection);
    }

    public int getEndPanelCol() {
        if (endOpening == null) {
            throw new IllegalStateException("End opening is not set.");
        }
        return endOpening.col * 2 + 1 + colDelta(endOpening.outerDirection);
    }

    public boolean isInBounds(int row, int col) {
        return row >= 0 && row < rows && col >= 0 && col < cols;
    }

    public void generate() {
        resetCells();
        carveFrom(0, 0);
        assignStartAndEndOnOuterWalls();
    }

    public boolean canMove(int fromRow, int fromCol, MazeCell.Direction direction) {
        if (!isInBounds(fromRow, fromCol)) {
            return false;
        }

        MazeCell current = grid[fromRow][fromCol];
        int nextRow = fromRow + rowDelta(direction);
        int nextCol = fromCol + colDelta(direction);
        if (!isInBounds(nextRow, nextCol)) {
            return canExitThroughStartOrEnd(fromRow, fromCol, direction, current);
        }

        MazeCell next = grid[nextRow][nextCol];
        return !current.hasWall(direction) && !next.hasWall(MazeCell.opposite(direction));
    }

    public String toAsciiArt() {
        return toAsciiArt('\u2593', ' ');
    }

    public String toAsciiArt(char wallChar, char pathChar) {
        int renderRows = rows * 2 + 1;
        int renderCols = cols * 2 + 1;
        char[][] canvas = new char[renderRows][renderCols];

        for (int r = 0; r < renderRows; r++) {
            for (int c = 0; c < renderCols; c++) {
                canvas[r][c] = wallChar;
            }
        }

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                MazeCell cell = grid[row][col];
                int centerRow = row * 2 + 1;
                int centerCol = col * 2 + 1;

                canvas[centerRow][centerCol] = pathChar;

                if (!cell.hasTopWall()) {
                    canvas[centerRow - 1][centerCol] = pathChar;
                }
                if (!cell.hasRightWall()) {
                    canvas[centerRow][centerCol + 1] = pathChar;
                }
                if (!cell.hasBottomWall()) {
                    canvas[centerRow + 1][centerCol] = pathChar;
                }
                if (!cell.hasLeftWall()) {
                    canvas[centerRow][centerCol - 1] = pathChar;
                }
            }
        }

        StringBuilder sb = new StringBuilder(renderRows * (renderCols + 1));
        for (int r = 0; r < renderRows; r++) {
            sb.append(canvas[r]);
            if (r < renderRows - 1) {
                sb.append('\n');
            }
        }
        return sb.toString();
    }

    public BufferedImage generateImage() {
        return generateImage(16, new Color(60, 60, 60), Color.WHITE, new Color(46, 204, 113), new Color(231, 76, 60));
    }

    public BufferedImage generateImage(int pixelPerTile, Color wallColor, Color pathColor) {
        return generateImage(pixelPerTile, wallColor, pathColor, new Color(46, 204, 113), new Color(231, 76, 60));
    }

    public BufferedImage generateImage(
            int pixelPerTile,
            Color wallColor,
            Color pathColor,
            Color startColor,
            Color endColor
    ) {
        if (pixelPerTile <= 0) {
            throw new IllegalArgumentException("pixelPerTile must be positive.");
        }

        boolean[][] wallGrid = buildWallGrid();
        int imageHeight = wallGrid.length * pixelPerTile;
        int imageWidth = wallGrid[0].length * pixelPerTile;

        BufferedImage image = new BufferedImage(imageWidth, imageHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            graphics.setColor(pathColor);
            graphics.fillRect(0, 0, imageWidth, imageHeight);

            graphics.setColor(wallColor);
            for (int r = 0; r < wallGrid.length; r++) {
                for (int c = 0; c < wallGrid[r].length; c++) {
                    if (wallGrid[r][c]) {
                        graphics.fillRect(c * pixelPerTile, r * pixelPerTile, pixelPerTile, pixelPerTile);
                    }
                }
            }

            if (startOpening != null) {
                graphics.setColor(startColor);
                int startRow = startOpening.row * 2 + 1 + rowDelta(startOpening.outerDirection);
                int startCol = startOpening.col * 2 + 1 + colDelta(startOpening.outerDirection);
                graphics.fillRect(startCol * pixelPerTile, startRow * pixelPerTile, pixelPerTile, pixelPerTile);
            }

            if (endOpening != null) {
                graphics.setColor(endColor);
                int endRow = endOpening.row * 2 + 1 + rowDelta(endOpening.outerDirection);
                int endCol = endOpening.col * 2 + 1 + colDelta(endOpening.outerDirection);
                graphics.fillRect(endCol * pixelPerTile, endRow * pixelPerTile, pixelPerTile, pixelPerTile);
            }
        } finally {
            graphics.dispose();
        }

        return image;
    }

    public BufferedImage generateImage(Path outputPath) throws IOException {
        return generateImage(outputPath, 16, new Color(60, 60, 60), Color.WHITE, new Color(46, 204, 113), new Color(231, 76, 60));
    }

    public BufferedImage generateImage(Path outputPath, int pixelPerTile, Color wallColor, Color pathColor) throws IOException {
        return generateImage(outputPath, pixelPerTile, wallColor, pathColor, new Color(46, 204, 113), new Color(231, 76, 60));
    }

    public BufferedImage generateImage(
            Path outputPath,
            int pixelPerTile,
            Color wallColor,
            Color pathColor,
            Color startColor,
            Color endColor
    ) throws IOException {
        BufferedImage image = generateImage(pixelPerTile, wallColor, pathColor, startColor, endColor);
        saveImage(image, outputPath);
        return image;
    }

    public void saveImage(Path outputPath) throws IOException {
        saveImage(generateImage(), outputPath);
    }

    public void saveImage(BufferedImage image, Path outputPath) throws IOException {
        Path parent = outputPath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        ImageIO.write(image, "png", outputPath.toFile());
    }

    private void initializeGrid() {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                grid[row][col] = new MazeCell(row, col);
            }
        }
    }

    private void resetCells() {
        startCell = null;
        endCell = null;
        startOpening = null;
        endOpening = null;

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                MazeCell cell = grid[row][col];
                cell.setVisited(false);
                cell.clearRoleTags();
                cell.addWall(MazeCell.Direction.TOP);
                cell.addWall(MazeCell.Direction.RIGHT);
                cell.addWall(MazeCell.Direction.BOTTOM);
                cell.addWall(MazeCell.Direction.LEFT);
            }
        }
    }

    private void carveFrom(int row, int col) {
        MazeCell current = grid[row][col];
        current.setVisited(true);

        List<MazeCell.Direction> directions = new ArrayList<>(List.of(MazeCell.Direction.values()));
        Collections.shuffle(directions, random);

        for (MazeCell.Direction direction : directions) {
            int nextRow = row + rowDelta(direction);
            int nextCol = col + colDelta(direction);

            if (!isInBounds(nextRow, nextCol)) {
                continue;
            }

            MazeCell neighbor = grid[nextRow][nextCol];
            if (neighbor.isVisited()) {
                continue;
            }

            current.removeWall(direction);
            neighbor.removeWall(MazeCell.opposite(direction));
            carveFrom(nextRow, nextCol);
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

    private void assignStartAndEndOnOuterWalls() {
        List<PerimeterOpening> openings = perimeterOpenings();
        if (openings.size() < 2) {
            throw new IllegalStateException("Maze is too small to place distinct start and end openings.");
        }

        PerimeterOpening startOpening = openings.get(random.nextInt(openings.size()));
        PerimeterOpening endOpening = farthestOpeningFrom(startOpening, openings);

        MazeCell start = grid[startOpening.row][startOpening.col];
        MazeCell end = grid[endOpening.row][endOpening.col];

        start.removeWall(startOpening.outerDirection);
        end.removeWall(endOpening.outerDirection);

        start.setStart(true);
        end.setEnd(true);
        startCell = start;
        endCell = end;
        this.startOpening = startOpening;
        this.endOpening = endOpening;
    }

    private boolean canExitThroughStartOrEnd(int fromRow, int fromCol, MazeCell.Direction direction, MazeCell current) {
        if (current.hasWall(direction)) {
            return false;
        }

        return matchesOpening(startOpening, fromRow, fromCol, direction)
                || matchesOpening(endOpening, fromRow, fromCol, direction);
    }

    private boolean matchesOpening(PerimeterOpening opening, int row, int col, MazeCell.Direction direction) {
        return opening != null
                && opening.row == row
                && opening.col == col
                && opening.outerDirection == direction;
    }

    private List<PerimeterOpening> perimeterOpenings() {
        List<PerimeterOpening> openings = new ArrayList<>();

        for (int col = 0; col < cols; col++) {
            openings.add(new PerimeterOpening(0, col, MazeCell.Direction.TOP));
            openings.add(new PerimeterOpening(rows - 1, col, MazeCell.Direction.BOTTOM));
        }

        for (int row = 0; row < rows; row++) {
            openings.add(new PerimeterOpening(row, 0, MazeCell.Direction.LEFT));
            openings.add(new PerimeterOpening(row, cols - 1, MazeCell.Direction.RIGHT));
        }

        return openings;
    }

    private PerimeterOpening farthestOpeningFrom(PerimeterOpening start, List<PerimeterOpening> openings) {
        PerimeterOpening best = null;
        int bestDistance = -1;

        for (PerimeterOpening candidate : openings) {
            if (candidate.sameCell(start)) {
                continue;
            }

            int distance = Math.abs(candidate.row - start.row) + Math.abs(candidate.col - start.col);
            if (distance > bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }

        if (best == null) {
            throw new IllegalStateException("Failed to choose end opening.");
        }
        return best;
    }

    private boolean[][] buildWallGrid() {
        int renderRows = rows * 2 + 1;
        int renderCols = cols * 2 + 1;
        boolean[][] walls = new boolean[renderRows][renderCols];

        for (int r = 0; r < renderRows; r++) {
            for (int c = 0; c < renderCols; c++) {
                walls[r][c] = true;
            }
        }

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                MazeCell cell = grid[row][col];
                int centerRow = row * 2 + 1;
                int centerCol = col * 2 + 1;

                walls[centerRow][centerCol] = false;
                if (!cell.hasTopWall()) {
                    walls[centerRow - 1][centerCol] = false;
                }
                if (!cell.hasRightWall()) {
                    walls[centerRow][centerCol + 1] = false;
                }
                if (!cell.hasBottomWall()) {
                    walls[centerRow + 1][centerCol] = false;
                }
                if (!cell.hasLeftWall()) {
                    walls[centerRow][centerCol - 1] = false;
                }
            }
        }

        return walls;
    }

    private static final class PerimeterOpening {
        private final int row;
        private final int col;
        private final MazeCell.Direction outerDirection;

        private PerimeterOpening(int row, int col, MazeCell.Direction outerDirection) {
            this.row = row;
            this.col = col;
            this.outerDirection = outerDirection;
        }

        private boolean sameCell(PerimeterOpening other) {
            return row == other.row && col == other.col;
        }
    }
}
