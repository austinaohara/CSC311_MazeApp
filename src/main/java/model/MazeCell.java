package model;

public class MazeCell {
    private final int row;
    private final int col;

    // Walls are true when present.
    private boolean topWall = true;
    private boolean rightWall = true;
    private boolean bottomWall = true;
    private boolean leftWall = true;

    private boolean visited;
    private boolean start;
    private boolean end;

    public enum Direction {
        TOP,
        RIGHT,
        BOTTOM,
        LEFT
    }

    public MazeCell(int row, int col) {
        this.row = row;
        this.col = col;
    }

    public int getRow() {
        return row;
    }

    public int getCol() {
        return col;
    }

    public boolean isVisited() {
        return visited;
    }

    public void setVisited(boolean visited) {
        this.visited = visited;
    }

    public boolean isStart() {
        return start;
    }

    public void setStart(boolean start) {
        this.start = start;
    }

    public boolean isEnd() {
        return end;
    }

    public void setEnd(boolean end) {
        this.end = end;
    }

    public void clearRoleTags() {
        start = false;
        end = false;
    }

    public boolean hasTopWall() {
        return topWall;
    }

    public boolean hasRightWall() {
        return rightWall;
    }

    public boolean hasBottomWall() {
        return bottomWall;
    }

    public boolean hasLeftWall() {
        return leftWall;
    }

    public boolean hasWall(Direction direction) {
        return switch (direction) {
            case TOP -> topWall;
            case RIGHT -> rightWall;
            case BOTTOM -> bottomWall;
            case LEFT -> leftWall;
        };
    }

    public void setWall(Direction direction, boolean present) {
        switch (direction) {
            case TOP -> topWall = present;
            case RIGHT -> rightWall = present;
            case BOTTOM -> bottomWall = present;
            case LEFT -> leftWall = present;
        }
    }

    public void removeWall(Direction direction) {
        setWall(direction, false);
    }

    public void addWall(Direction direction) {
        setWall(direction, true);
    }

    public static Direction opposite(Direction direction) {
        return switch (direction) {
            case TOP -> Direction.BOTTOM;
            case RIGHT -> Direction.LEFT;
            case BOTTOM -> Direction.TOP;
            case LEFT -> Direction.RIGHT;
        };
    }

    @Override
    public String toString() {
        return "MazeCell{" +
                "row=" + row +
                ", col=" + col +
                ", topWall=" + topWall +
                ", rightWall=" + rightWall +
                ", bottomWall=" + bottomWall +
                ", leftWall=" + leftWall +
                ", visited=" + visited +
                ", start=" + start +
                ", end=" + end +
                '}';
    }
}
