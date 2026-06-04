package snakegame;

import java.awt.*;
import java.util.Random;

public class Food {
    public enum Type {
        NORMAL(10, 1, 1, new Color(255, 80, 80), "🍎"),
        GOLDEN(30, 0, 3, new Color(255, 215, 0), "⭐"),
        SPEED(15, 1, 0, new Color(255, 150, 50), "⚡"),
        SLOW(15, 1, 0, new Color(80, 150, 255), "❄"),
        SHIELD(20, 1, 0, new Color(100, 200, 255), "🛡"),
        GHOST(20, 1, 0, new Color(180, 100, 255), "👻"),
        BOMB(5, 0, -3, new Color(100, 100, 100), "💣");

        final int score;
        final int growth; // segments to grow (0 = no growth)
        final int bonus;  // bonus/malus score
        final Color color;
        final String emoji;

        Type(int score, int growth, int bonus, Color color, String emoji) {
            this.score = score;
            this.growth = growth;
            this.bonus = bonus;
            this.color = color;
            this.emoji = emoji;
        }
    }

    private Point position;
    private Type type;
    private final Random rand = new Random();

    public Food() {
        spawn(10, 10, null);
    }

    public void spawn(int gridW, int gridH, Snake snake) {
        // Weighted random type selection
        Type[] types = Type.values();
        double[] weights = {0.45, 0.10, 0.08, 0.08, 0.08, 0.08, 0.13};
        double r = rand.nextDouble();
        double cum = 0;
        type = Type.NORMAL;
        for (int i = 0; i < types.length; i++) {
            cum += weights[i];
            if (r <= cum) {
                type = types[i];
                break;
            }
        }

        // Find free position
        int maxAttempts = 500;
        do {
            position = new Point(rand.nextInt(gridW), rand.nextInt(gridH));
            maxAttempts--;
        } while (snake != null && snake.occupies(position) && maxAttempts > 0);
    }

    public Point getPosition() { return position; }
    public Type getType() { return type; }

    public void draw(Graphics2D g, int cellSize, int animFrame) {
        if (position == null) return;

        int x = position.x * cellSize;
        int y = position.y * cellSize;
        int pad = cellSize / 6;

        // Pulsing effect
        float pulse = 1.0f + 0.1f * (float) Math.sin(animFrame * 0.1);
        int size = (int) ((cellSize - 2 * pad) * pulse);
        int offset = (cellSize - size) / 2;

        // Glow
        g.setColor(new Color(type.color.getRed(), type.color.getGreen(), type.color.getBlue(), 40));
        int glowSize = (int) (size * 1.4);
        int glowOff = (cellSize - glowSize) / 2;
        g.fillOval(x + glowOff, y + glowOff, glowSize, glowSize);

        // Main shape
        g.setColor(type.color);
        if (type == Type.BOMB) {
            // Bomb: circle with X
            g.fillOval(x + offset, y + offset, size, size);
            g.setColor(Color.RED);
            g.setStroke(new BasicStroke(2));
            g.drawLine(x + offset + 2, y + offset + 2, x + offset + size - 2, y + offset + size - 2);
            g.drawLine(x + offset + size - 2, y + offset + 2, x + offset + 2, y + offset + size - 2);
            g.setStroke(new BasicStroke(1));
        } else if (type == Type.GOLDEN) {
            // Star shape
            g.fillOval(x + offset, y + offset, size, size);
            g.setColor(Color.WHITE);
            g.setFont(new Font("SansSerif", Font.BOLD, cellSize / 3));
            g.drawString("★", x + cellSize / 3, y + cellSize * 2 / 3);
        } else {
            g.fillOval(x + offset, y + offset, size, size);
        }

        // Inner highlight
        g.setColor(new Color(255, 255, 255, 60));
        g.fillOval(x + offset + 3, y + offset + 3, size / 3, size / 3);
    }
}
