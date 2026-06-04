package snakegame;

import java.awt.*;
import java.util.ArrayDeque;
import java.util.Deque;

public class Snake {
    public enum Direction { UP, DOWN, LEFT, RIGHT }

    private final Deque<Point> body = new ArrayDeque<>();
    private Direction dir = Direction.RIGHT;
    private Direction nextDir = Direction.RIGHT;
    private boolean growing = false;
    private boolean alive = true;

    // Power-up states
    private boolean shieldActive = false;
    private boolean ghostActive = false;
    private int speedMultiplier = 1; // 1 = normal, 2 = fast

    // Timing
    private int shieldTurns = 0;
    private int ghostTurns = 0;
    private int speedTurns = 0;

    private static final int MAX_POWER_TURNS = 80;

    // Colors for gradient body
    private static final Color HEAD_COLOR = new Color(50, 200, 80);
    private static final Color BODY_START = new Color(60, 220, 90);
    private static final Color BODY_END = new Color(30, 150, 60);
    private static final Color SHIELD_GLOW = new Color(100, 200, 255, 80);
    private static final Color GHOST_GLOW = new Color(180, 100, 255, 60);

    public Snake(int startX, int startY) {
        body.addFirst(new Point(startX, startY));
        body.addLast(new Point(startX - 1, startY));
        body.addLast(new Point(startX - 2, startY));
        body.addLast(new Point(startX - 3, startY));
    }

    public void setDirection(Direction d) {
        // Prevent 180-degree turn
        if ((dir == Direction.UP && d == Direction.DOWN) ||
            (dir == Direction.DOWN && d == Direction.UP) ||
            (dir == Direction.LEFT && d == Direction.RIGHT) ||
            (dir == Direction.RIGHT && d == Direction.LEFT)) {
            return;
        }
        nextDir = d;
    }

    public Point getHead() {
        return body.peekFirst();
    }

    public Deque<Point> getBody() {
        return body;
    }

    public int length() {
        return body.size();
    }

    public boolean isAlive() { return alive; }
    public boolean hasShield() { return shieldActive; }
    public boolean hasGhost() { return ghostActive; }
    public int getSpeedMultiplier() { return speedMultiplier; }

    public void applyShield() { shieldActive = true; shieldTurns = MAX_POWER_TURNS; }
    public void applyGhost() { ghostActive = true; ghostTurns = MAX_POWER_TURNS; }
    public void applySpeedBoost() { speedMultiplier = 2; speedTurns = MAX_POWER_TURNS; }

    /**
     * Move one step. Returns the tail that was removed (for potential re-add on grow).
     */
    public Point move(int gridWidth, int gridHeight, boolean wrapWalls) {
        if (!alive) return null;

        dir = nextDir;

        Point head = body.peekFirst();
        Point newHead;
        switch (dir) {
            case UP:    newHead = new Point(head.x, head.y - 1); break;
            case DOWN:  newHead = new Point(head.x, head.y + 1); break;
            case LEFT:  newHead = new Point(head.x - 1, head.y); break;
            default:
            case RIGHT: newHead = new Point(head.x + 1, head.y); break;
        }

        // Wall handling
        if (wrapWalls) {
            newHead.x = (newHead.x + gridWidth) % gridWidth;
            newHead.y = (newHead.y + gridHeight) % gridHeight;
        } else if (newHead.x < 0 || newHead.x >= gridWidth ||
                   newHead.y < 0 || newHead.y >= gridHeight) {
            if (shieldActive) {
                // Shield absorbs wall collision
                shieldActive = false;
                shieldTurns = 0;
                // Bounce back
                newHead = new Point(head.x, head.y);
                switch (dir) {
                    case UP:    dir = Direction.DOWN;  break;
                    case DOWN:  dir = Direction.UP;    break;
                    case LEFT:  dir = Direction.RIGHT; break;
                    default:
                    case RIGHT: dir = Direction.LEFT;  break;
                }
                nextDir = dir;
            } else {
                alive = false;
                return null;
            }
        }

        body.addFirst(newHead);

        Point tail = null;
        if (growing) {
            growing = false;
        } else {
            tail = body.removeLast();
        }

        // Self-collision check
        if (alive) {
            boolean selfHit = false;
            int count = 0;
            for (Point p : body) {
                if (count > 0 && p.equals(newHead)) {
                    selfHit = true;
                    break;
                }
                count++;
            }
            if (selfHit) {
                if (shieldActive) {
                    shieldActive = false;
                    shieldTurns = 0;
                } else {
                    alive = false;
                }
            }
        }

        // Decrement power timers
        if (shieldActive && --shieldTurns <= 0) shieldActive = false;
        if (ghostActive && --ghostTurns <= 0) ghostActive = false;
        if (speedMultiplier > 1 && --speedTurns <= 0) speedMultiplier = 1;

        return tail;
    }

    public void grow() {
        growing = true;
    }

    /**
     * Check if a given point overlaps with the snake's body.
     */
    public boolean occupies(Point p) {
        for (Point seg : body) {
            if (seg.equals(p)) return true;
        }
        return false;
    }

    public boolean occupiesExceptTail(Point p) {
        boolean first = true;
        for (Point seg : body) {
            if (first) { first = false; continue; }
            if (seg.equals(p)) return true;
        }
        return false;
    }

    public void draw(Graphics2D g, int cellSize) {
        int idx = 0;
        int total = body.size();

        for (Point p : body) {
            if (idx == 0) {
                // Head
                g.setColor(HEAD_COLOR);
                g.fillRoundRect(p.x * cellSize + 1, p.y * cellSize + 1, cellSize - 2, cellSize - 2, 8, 8);

                // Eyes
                g.setColor(Color.WHITE);
                int eyeSize = cellSize / 5;
                int cx = p.x * cellSize + cellSize / 2;
                int cy = p.y * cellSize + cellSize / 2;
                int eo = cellSize / 4;

                int ex1, ey1, ex2, ey2;
                switch (dir) {
                    case RIGHT:
                        ex1 = cx + eo; ey1 = cy - eo/2;
                        ex2 = cx + eo; ey2 = cy + eo/2;
                        break;
                    case LEFT:
                        ex1 = cx - eo; ey1 = cy - eo/2;
                        ex2 = cx - eo; ey2 = cy + eo/2;
                        break;
                    case UP:
                        ex1 = cx - eo/2; ey1 = cy - eo;
                        ex2 = cx + eo/2; ey2 = cy - eo;
                        break;
                    default: // DOWN
                        ex1 = cx - eo/2; ey1 = cy + eo;
                        ex2 = cx + eo/2; ey2 = cy + eo;
                        break;
                }

                g.fillOval(ex1 - eyeSize/2, ey1 - eyeSize/2, eyeSize, eyeSize);
                g.fillOval(ex2 - eyeSize/2, ey2 - eyeSize/2, eyeSize, eyeSize);

                // Pupils
                g.setColor(Color.BLACK);
                g.fillOval(ex1 - eyeSize/4, ey1 - eyeSize/4, eyeSize/2, eyeSize/2);
                g.fillOval(ex2 - eyeSize/4, ey2 - eyeSize/4, eyeSize/2, eyeSize/2);

            } else {
                // Body segment with gradient
                float t = (float) idx / total;
                int r = lerp(BODY_START.getRed(), BODY_END.getRed(), t);
                int gv = lerp(BODY_START.getGreen(), BODY_END.getGreen(), t);
                int b = lerp(BODY_START.getBlue(), BODY_END.getBlue(), t);
                g.setColor(new Color(r, gv, b));
                g.fillRoundRect(p.x * cellSize + 2, p.y * cellSize + 2, cellSize - 4, cellSize - 4, 6, 6);
            }

            idx++;
        }

        // Shield glow
        if (shieldActive) {
            Point head = body.peekFirst();
            g.setColor(SHIELD_GLOW);
            int s = cellSize + 6;
            g.setStroke(new BasicStroke(3));
            g.drawRoundRect(head.x * cellSize - 3, head.y * cellSize - 3, s, s, 10, 10);
            g.setStroke(new BasicStroke(1));
        }

        // Ghost glow
        if (ghostActive) {
            Point head = body.peekFirst();
            g.setColor(GHOST_GLOW);
            int s = cellSize + 10;
            g.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 0, new float[]{4}, 0));
            g.drawRoundRect(head.x * cellSize - 5, head.y * cellSize - 5, s, s, 12, 12);
            g.setStroke(new BasicStroke(1));
        }
    }

    private static int lerp(int a, int b, float t) {
        return (int) (a + (b - a) * t);
    }
}
