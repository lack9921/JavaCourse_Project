package snakegame;

import java.awt.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class ParticleEngine {
    private final List<Particle> particles = new ArrayList<>();
    private final Random rand = new Random();

    private static class Particle {
        double x, y, vx, vy;
        int life, maxLife;
        Color color;
        int size;

        Particle(double x, double y, Color color, Random rand) {
            this.x = x;
            this.y = y;
            this.vx = (rand.nextDouble() - 0.5) * 6;
            this.vy = (rand.nextDouble() - 0.5) * 6;
            this.color = color;
            this.maxLife = 30 + rand.nextInt(20);
            this.life = this.maxLife;
            this.size = 3 + rand.nextInt(4);
        }

        boolean update() {
            x += vx;
            y += vy;
            vy += 0.1; // gravity
            vx *= 0.96; // friction
            vy *= 0.96;
            life--;
            size = Math.max(1, size - 1);
            return life > 0;
        }

        void draw(Graphics2D g) {
            float alpha = Math.min(1f, (float) life / maxLife);
            g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), (int)(alpha * 200)));
            g.fillOval((int)x - size/2, (int)y - size/2, size, size);
        }
    }

    public void emit(int cellX, int cellY, int cellSize, Color color, int count) {
        double cx = cellX * cellSize + cellSize / 2.0;
        double cy = cellY * cellSize + cellSize / 2.0;
        for (int i = 0; i < count; i++) {
            particles.add(new Particle(cx, cy, color, rand));
        }
    }

    public void emitExplosion(int cellX, int cellY, int cellSize, Color color, int count) {
        double cx = cellX * cellSize + cellSize / 2.0;
        double cy = cellY * cellSize + cellSize / 2.0;
        for (int i = 0; i < count; i++) {
            Particle p = new Particle(cx, cy, color, rand);
            double angle = rand.nextDouble() * 2 * Math.PI;
            double speed = 2 + rand.nextDouble() * 5;
            p.vx = Math.cos(angle) * speed;
            p.vy = Math.sin(angle) * speed;
            p.size = 4 + rand.nextInt(6);
            particles.add(p);
        }
    }

    public void emitScorePopup(int cellX, int cellY, int cellSize, Color color, int amount) {
        // Big burst for score
        emitExplosion(cellX, cellY, cellSize, color, 15 + Math.abs(amount) * 3);
    }

    public void emitDeath(int cellX, int cellY, int cellSize, Color color) {
        // Massive explosion on death
        emitExplosion(cellX, cellY, cellSize, color, 50);
        // Secondary particles
        for (int i = 0; i < 30; i++) {
            double cx = cellX * cellSize + cellSize / 2.0;
            double cy = cellY * cellSize + cellSize / 2.0;
            Particle p = new Particle(cx, cy, Color.WHITE, rand);
            double angle = rand.nextDouble() * 2 * Math.PI;
            double speed = 3 + rand.nextDouble() * 8;
            p.vx = Math.cos(angle) * speed;
            p.vy = Math.sin(angle) * speed;
            p.size = 2 + rand.nextInt(3);
            p.maxLife = 60;
            p.life = p.maxLife;
            particles.add(p);
        }
    }

    public void update() {
        particles.removeIf(p -> !p.update());
    }

    public void draw(Graphics2D g) {
        for (Particle p : particles) {
            p.draw(g);
        }
    }

    public void clear() {
        particles.clear();
    }
}
